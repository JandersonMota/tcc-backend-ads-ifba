package br.com.juridora.cliente.aplicacao;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.cliente.ClienteAlteradoEvent;
import br.com.juridora.cliente.ClienteCadastradoEvent;
import br.com.juridora.cliente.ClienteDesativadoEvent;
import br.com.juridora.cliente.ClienteExcluidoEvent;
import br.com.juridora.cliente.ClienteReativadoEvent;
import br.com.juridora.cliente.DadosCadastraisCliente;
import br.com.juridora.cliente.VinculosDoCliente;
import br.com.juridora.cliente.VinculosFinanceirosDoCliente;
import br.com.juridora.cliente.dominio.Cliente;
import br.com.juridora.cliente.dominio.ClienteNaoEncontradoException;
import br.com.juridora.cliente.dominio.ClienteRepositorio;
import br.com.juridora.cliente.dominio.Endereco;
import br.com.juridora.cliente.dominio.EstadoCivil;
import br.com.juridora.cliente.dominio.FiltroClientes;
import br.com.juridora.cliente.dominio.QualificacaoCivil;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.escritorio.EscritorioApi;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestão dos clientes do escritório (HU13, RF11): cadastrar, consultar, editar, desativar,
 * reativar e excluir. Tudo roda no tenant do token e sob RLS: cliente de outro escritório não
 * é encontrado e responde 404 (RN02). A permissão ({@code CLIENTE_*}) é exigida no controller.
 * <p>
 * Regras:
 * <ul>
 *   <li>o documento é um CPF (PF) ou CNPJ (PJ) válido e único no escritório (RN10);</li>
 *   <li>cadastrar respeita o limite de clientes do plano (RN09), que conta ativos e
 *       desativados: só excluir libera vaga;</li>
 *   <li>cada mudança publica um evento, e só quando algo muda (a auditoria o registra).</li>
 *   <li>cliente vinculado a processo não é excluído (RN13, HU15); pode ser desativado;</li>
 *   <li>cliente com honorário também não é excluído (HU22).</li>
 * </ul>
 */
@Service
public class GestaoClientesServico {

	private final ClienteRepositorio clientes;
	private final VinculosDoCliente vinculos;
	private final VinculosFinanceirosDoCliente financeiro;
	private final EscritorioApi escritorioApi;
	private final TenantContext tenantContext;
	private final ApplicationEventPublisher eventos;
	private final Clock relogio;

	GestaoClientesServico(ClienteRepositorio clientes, VinculosDoCliente vinculos,
			VinculosFinanceirosDoCliente financeiro, EscritorioApi escritorioApi, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.clientes = clientes;
		this.vinculos = vinculos;
		this.financeiro = financeiro;
		this.escritorioApi = escritorioApi;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws ValidacaoException se algum dado for inválido
	 * @throws br.com.juridora.cliente.dominio.DocumentoJaCadastradoException se o documento já existir no escritório
	 * @throws LimiteDeClientesAtingidoException se o escritório já tiver o máximo de clientes do plano
	 */
	@Transactional
	public DadosCliente cadastrar(SalvarClienteComando comando) {
		// Valida antes de travar o limite: dado inválido não espera na fila de ninguém.
		Cliente novo = new Cliente(comando.tipo(), comando.nome(), comando.documento(),
				qualificacao(comando), comando.email(), comando.telefones(), endereco(comando));
		garantirVagaNoPlano();
		Cliente gravado = clientes.adicionar(novo);
		eventos.publishEvent(new ClienteCadastradoEvent(tenantContext.tenantAtual(), gravado.getId(),
				dadosCadastrais(gravado), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosCliente.de(gravado);
	}

	@Transactional(readOnly = true)
	public Page<DadosCliente> listar(FiltroClientes filtro, Pageable pagina) {
		return clientes.listar(filtro, pagina).map(DadosCliente::de);
	}

	@Transactional(readOnly = true)
	public DadosCliente buscar(UUID id) {
		return DadosCliente.de(encontrar(id));
	}

	/**
	 * Substitui os dados cadastrais; vale também para cliente desativado (RN09).
	 *
	 * @throws ValidacaoException se algum dado for inválido
	 * @throws br.com.juridora.cliente.dominio.DocumentoJaCadastradoException se o documento novo já existir no escritório
	 */
	@Transactional
	public DadosCliente alterar(UUID id, SalvarClienteComando comando) {
		Cliente cliente = encontrar(id);
		DadosCadastraisCliente anteriores = dadosCadastrais(cliente);
		cliente.alterar(comando.tipo(), comando.nome(), comando.documento(), qualificacao(comando), comando.email(),
				comando.telefones(), endereco(comando));
		Cliente atualizado = clientes.atualizar(cliente);
		DadosCadastraisCliente atuais = dadosCadastrais(atualizado);
		// Salvar os mesmos dados não é alteração: não gera registro na auditoria.
		if (!anteriores.equals(atuais)) {
			eventos.publishEvent(new ClienteAlteradoEvent(tenantContext.tenantAtual(), id, anteriores, atuais,
					tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosCliente.de(atualizado);
	}

	/** Desativa o cliente: sai da lista padrão, mas continua contando no limite (RN09). Desativar quem já está desativado não muda nada. */
	@Transactional
	public void desativar(UUID id) {
		Cliente cliente = encontrar(id);
		if (cliente.desativar()) {
			clientes.atualizar(cliente);
			eventos.publishEvent(new ClienteDesativadoEvent(tenantContext.tenantAtual(), id,
					tenantContext.usuarioAtual(), relogio.instant()));
		}
	}

	/**
	 * Volta o cliente para os ativos. Não confere o limite: desativado já conta nele (RN09).
	 * Reativar quem já está ativo não muda nada.
	 */
	@Transactional
	public void reativar(UUID id) {
		Cliente cliente = encontrar(id);
		if (cliente.reativar()) {
			clientes.atualizar(cliente);
			eventos.publishEvent(new ClienteReativadoEvent(tenantContext.tenantAtual(), id,
					tenantContext.usuarioAtual(), relogio.instant()));
		}
	}

	/**
	 * Exclui o cliente de vez, ativo ou desativado, se não estiver vinculado a nenhum processo (RN13).
	 * <p>
	 * Concorrência: o cliente é travado ({@code FOR UPDATE}) antes de conferir os vínculos. Quem o
	 * vincula a um processo trava o cliente para leitura ({@code FOR SHARE}, {@code ClienteApi}):
	 * se chegou antes, a exclusão espera e enxerga o vínculo; se chegou depois, não o encontra mais.
	 *
	 * O mesmo vale para os honorários (HU22) e as contas a receber (HU23): quem os grava com um
	 * cliente novo trava o cliente para leitura.
	 *
	 * @throws ClienteVinculadoAProcessoException se algum processo do escritório tiver o cliente
	 * @throws ClienteComHonorariosException se o cliente tiver honorário (HU22)
	 * @throws ClienteComContasException se o cliente tiver conta a receber (HU23)
	 * @throws ClienteComContratosException se o cliente tiver contrato (HU31)
	 */
	@Transactional
	public void excluir(UUID id) {
		Cliente cliente = clientes.buscarComTravaDeEscrita(id).orElseThrow(ClienteNaoEncontradoException::new);
		if (vinculos.possuiProcessos(id)) {
			throw new ClienteVinculadoAProcessoException();
		}
		if (financeiro.possuiHonorarios(id)) {
			throw new ClienteComHonorariosException();
		}
		if (financeiro.possuiContasAReceber(id)) {
			throw new ClienteComContasException();
		}
		if (financeiro.possuiContratos(id)) {
			throw new ClienteComContratosException();
		}
		clientes.excluir(cliente);
		eventos.publishEvent(new ClienteExcluidoEvent(tenantContext.tenantAtual(), id, cliente.getTipo().name(),
				cliente.getNome(), cliente.getDocumento(), tenantContext.usuarioAtual(), relogio.instant()));
	}

	private Cliente encontrar(UUID id) {
		return clientes.buscar(id).orElseThrow(ClienteNaoEncontradoException::new);
	}

	private void garantirVagaNoPlano() {
		int limite = escritorioApi.limitesDoPlano().clientes();
		if (clientes.contarComTrava() >= limite) {
			throw new LimiteDeClientesAtingidoException(limite);
		}
	}

	private static QualificacaoCivil qualificacao(SalvarClienteComando comando) {
		return new QualificacaoCivil(comando.nacionalidade(), comando.estadoCivil(), comando.profissao());
	}

	private static Endereco endereco(SalvarClienteComando comando) {
		return comando.endereco() == null ? null : comando.endereco().paraDominio();
	}

	static DadosCadastraisCliente dadosCadastrais(Cliente cliente) {
		QualificacaoCivil qualificacao = cliente.getQualificacao();
		boolean semQualificacao = qualificacao == null;
		EstadoCivil estadoCivil = semQualificacao ? null : qualificacao.getEstadoCivil();
		Endereco endereco = cliente.getEndereco();
		boolean semEndereco = endereco == null;
		return new DadosCadastraisCliente(cliente.getTipo().name(), cliente.getNome(), cliente.getDocumento(),
				semQualificacao ? null : qualificacao.getNacionalidade(),
				estadoCivil == null ? null : estadoCivil.name(),
				semQualificacao ? null : qualificacao.getProfissao(),
				cliente.getEmail(), cliente.getTelefones(),
				semEndereco ? null : endereco.getCep(),
				semEndereco ? null : endereco.getLogradouro(),
				semEndereco ? null : endereco.getNumero(),
				semEndereco ? null : endereco.getComplemento(),
				semEndereco ? null : endereco.getBairro(),
				semEndereco ? null : endereco.getCidade(),
				semEndereco ? null : endereco.getUf());
	}

}
