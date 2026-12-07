package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.List;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.escritorio.EscritorioApi;
import br.com.juridora.processo.ProcessoCadastradoEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarProcessoComando;
import br.com.juridora.processo.aplicacao.consulta.DadosProcesso;
import br.com.juridora.processo.dominio.modelo.NumeroCnj;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastra um processo, já ativo (HU14, RF12). O número CNJ é válido e único no escritório
 * (RN11), e o escritório precisa ter vaga no plano: todo processo conta, qualquer que seja o
 * status (RN09).
 */
@Service
public class CadastrarProcessoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final EscritorioApi escritorioApi;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	CadastrarProcessoCasoDeUso(ProcessoRepositorio processos, EscritorioApi escritorioApi,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.escritorioApi = escritorioApi;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws br.com.juridora.processo.dominio.modelo.NumeroCnjJaCadastradoException se o número já existir no escritório
	 * @throws LimiteDeProcessosAtingidoException se o escritório já tiver o máximo de processos do plano
	 */
	@Transactional
	public DadosProcesso cadastrar(SalvarProcessoComando comando) {
		// Valida antes de travar o limite: dado inválido não espera na fila de ninguém.
		Processo novo = new Processo(NumeroCnj.de(comando.numeroCnj()), comando.comarca(), comando.vara(),
				comando.classe(), comando.assunto(), comando.valorCausa(), comando.dataDistribuicao(),
				Retratos.hoje(relogio));
		int limite = escritorioApi.limitesDoPlano().processos();
		if (processos.contarComTrava() >= limite) {
			throw new LimiteDeProcessosAtingidoException(limite);
		}
		Processo gravado = processos.adicionar(novo);
		eventos.publishEvent(new ProcessoCadastradoEvent(tenantContext.tenantAtual(), gravado.getId(),
				Retratos.dadosCadastrais(gravado), tenantContext.usuarioAtual(), relogio.instant()));
		// Processo novo ainda não tem clientes (HU15).
		return DadosProcesso.de(gravado, List.of());
	}

}
