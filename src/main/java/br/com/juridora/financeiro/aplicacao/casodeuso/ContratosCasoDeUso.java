package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContratoAlteradoEvent;
import br.com.juridora.financeiro.ContratoExcluidoEvent;
import br.com.juridora.financeiro.ContratoRegistradoEvent;
import br.com.juridora.financeiro.ContratoStatusAlteradoEvent;
import br.com.juridora.financeiro.DadosContrato;
import br.com.juridora.financeiro.aplicacao.comando.SalvarContratoComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoContrato;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.Contrato;
import br.com.juridora.financeiro.dominio.modelo.ContratoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.repositorio.ContratoRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Contratos com clientes (HU31, RF31): registrar, editar, excluir e mudar o status. Cliente ativo e,
 * se informado, processo não desativado que tenha o cliente (como no honorário). Só o contrato
 * vigente é editado; com honorários, ele não muda de cliente nem de processo, não fica abaixo da
 * soma deles e não é excluído. As mudanças travam o contrato ({@code FOR UPDATE}), como a
 * conferência dos honorários, para a soma não mudar no meio.
 */
@Service
public class ContratosCasoDeUso {

	private final ContratoRepositorio contratos;

	private final HonorarioRepositorio honorarios;

	private final ConferenciaDeClienteEProcesso vinculos;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	ContratosCasoDeUso(ContratoRepositorio contratos, HonorarioRepositorio honorarios,
			ConferenciaDeClienteEProcesso vinculos, TenantContext tenantContext, ApplicationEventPublisher eventos,
			Clock relogio) {
		this.contratos = contratos;
		this.honorarios = honorarios;
		this.vinculos = vinculos;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws ClienteNaoVinculavelException se o cliente não existir no escritório ou estiver desativado
	 * @throws ProcessoNaoVinculavelException se o processo não existir no escritório ou estiver desativado
	 * @throws ClienteForaDoProcessoException se o cliente não estiver vinculado ao processo
	 */
	@Transactional
	public DadosDoContrato registrar(SalvarContratoComando comando) {
		Contrato contrato = new Contrato(comando.clienteId(), comando.processoId(), comando.objeto(),
				Valores.dinheiro(comando.valor(), "do contrato"), comando.inicio(), comando.fim());
		vinculos.conferir(null, null, comando.clienteId(), comando.processoId());
		contrato = contratos.gravar(contrato);
		eventos.publishEvent(new ContratoRegistradoEvent(tenantContext.tenantAtual(), contrato.getId(),
				Retratos.dados(contrato), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDoContrato.de(contrato, Dinheiro.ZERO, Conta.hoje(relogio));
	}

	/**
	 * Substitui os dados do contrato vigente. Sem mudança, não grava nem gera evento.
	 *
	 * @throws ContratoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws br.com.juridora.financeiro.dominio.modelo.ContratoNaoEditavelException se estiver encerrado ou cancelado
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se algum dado for inválido
	 * @throws ClienteNaoVinculavelException se o cliente novo não existir ou estiver desativado
	 * @throws ProcessoNaoVinculavelException se o processo novo não existir ou estiver desativado
	 * @throws ClienteForaDoProcessoException se o cliente não estiver vinculado ao processo
	 * @throws ContratoComHonorariosException se mudar o cliente ou o processo de um contrato com honorários
	 * @throws ContratoAbaixoDosHonorariosException se o valor ficar abaixo da soma dos honorários
	 */
	@Transactional
	public DadosDoContrato alterar(UUID id, SalvarContratoComando comando) {
		Contrato contrato = encontrarParaAlterar(id);
		contrato.exigirVigente();
		Dinheiro valor = Valores.dinheiro(comando.valor(), "do contrato");
		Dinheiro soma = honorarios.somarDoContrato(id, null);
		if (soma.positivo()) {
			if (!Objects.equals(contrato.getClienteId(), comando.clienteId())
					|| !Objects.equals(contrato.getProcessoId(), comando.processoId())) {
				throw ContratoComHonorariosException.nosVinculos();
			}
			if (soma.maiorQue(valor)) {
				throw new ContratoAbaixoDosHonorariosException(soma);
			}
		}
		vinculos.conferir(contrato.getClienteId(), contrato.getProcessoId(), comando.clienteId(),
				comando.processoId());
		DadosContrato anteriores = Retratos.dados(contrato);
		if (contrato.alterar(comando.clienteId(), comando.processoId(), comando.objeto(), valor, comando.inicio(),
				comando.fim())) {
			contrato = contratos.gravar(contrato);
			eventos.publishEvent(new ContratoAlteradoEvent(tenantContext.tenantAtual(), id, anteriores,
					Retratos.dados(contrato), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDoContrato.de(contrato, soma, Conta.hoje(relogio));
	}

	/** O serviço terminou: vigente → encerrado. */
	@Transactional
	public DadosDoContrato encerrar(UUID id) {
		return mudarStatus(id, Contrato::encerrar);
	}

	/** O contrato foi desfeito: vigente → cancelado. */
	@Transactional
	public DadosDoContrato cancelar(UUID id) {
		return mudarStatus(id, Contrato::cancelar);
	}

	/** Encerrado ou cancelado → vigente. */
	@Transactional
	public DadosDoContrato reabrir(UUID id) {
		return mudarStatus(id, Contrato::reabrir);
	}

	/**
	 * @throws ContratoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws ContratoComHonorariosException se o contrato tiver honorários
	 */
	@Transactional
	public void excluir(UUID id) {
		Contrato contrato = encontrarParaAlterar(id);
		if (honorarios.existeDoContrato(id)) {
			throw ContratoComHonorariosException.naExclusao();
		}
		contratos.excluir(contrato);
		eventos.publishEvent(new ContratoExcluidoEvent(tenantContext.tenantAtual(), id, Retratos.dados(contrato),
				tenantContext.usuarioAtual(), relogio.instant()));
	}

	/**
	 * Aplica a ação; sem mudança (o status já era o pedido), não grava nem gera evento.
	 *
	 * @throws ContratoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws br.com.juridora.financeiro.dominio.modelo.TransicaoDeContratoInvalidaException fora do fluxo
	 */
	private DadosDoContrato mudarStatus(UUID id, Predicate<Contrato> acao) {
		Contrato contrato = encontrarParaAlterar(id);
		DadosContrato anteriores = Retratos.dados(contrato);
		if (acao.test(contrato)) {
			contrato = contratos.gravar(contrato);
			eventos.publishEvent(new ContratoStatusAlteradoEvent(tenantContext.tenantAtual(), id, anteriores,
					Retratos.dados(contrato), tenantContext.usuarioAtual(), relogio.instant()));
		}
		LocalDate hoje = Conta.hoje(relogio);
		return DadosDoContrato.de(contrato, honorarios.somarDoContrato(id, null), hoje);
	}

	private Contrato encontrarParaAlterar(UUID id) {
		return contratos.buscarParaAlterar(id).orElseThrow(ContratoNaoEncontradoException::new);
	}

}
