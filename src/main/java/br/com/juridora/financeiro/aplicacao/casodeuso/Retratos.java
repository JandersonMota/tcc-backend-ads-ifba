package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.financeiro.DadosConta;
import br.com.juridora.financeiro.DadosContrato;
import br.com.juridora.financeiro.DadosHonorario;
import br.com.juridora.financeiro.DadosPagamento;
import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Contrato;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.modelo.Pagamento;

/** Apoio dos casos de uso: o retrato do honorário, do contrato e das contas para os eventos. */
final class Retratos {

	private Retratos() {
	}

	static DadosHonorario dados(Honorario honorario) {
		return new DadosHonorario(texto(honorario.getClienteId()), texto(honorario.getProcessoId()),
				honorario.getTipo().name(), honorario.getValor().toString(), honorario.getDescricao(),
				texto(honorario.getContratoId()));
	}

	static DadosContrato dados(Contrato contrato) {
		return new DadosContrato(texto(contrato.getClienteId()), texto(contrato.getProcessoId()), contrato.getObjeto(),
				contrato.getValor().toString(), contrato.getInicio().toString(),
				contrato.getFim() == null ? null : contrato.getFim().toString(), contrato.getStatus().name());
	}

	static DadosConta dados(ContaReceber conta) {
		return dados(conta, texto(conta.getClienteId()), texto(conta.getHonorarioId()), null);
	}

	static DadosConta dados(ContaPagar conta) {
		return dados(conta, null, null, conta.getFornecedor());
	}

	private static DadosConta dados(Conta conta, String clienteId, String honorarioId, String fornecedor) {
		return new DadosConta(clienteId, honorarioId, fornecedor, conta.getDescricao(), conta.getValor().toString(),
				conta.getVencimento().toString(), conta.getStatus().name(),
				texto(conta.getClassificacao().categoriaId()), texto(conta.getClassificacao().centroCustoId()),
				texto(conta.getParcelamentoId()), conta.getParcela());
	}

	/** O pagamento com o status gravado da conta depois dele (ou do estorno). */
	static DadosPagamento dados(Pagamento pagamento, Conta conta) {
		return new DadosPagamento(texto(pagamento.getId()), pagamento.getData().toString(),
				pagamento.getValor().toString(), pagamento.getForma().name(), conta.getStatus().name());
	}

	static String texto(UUID id) {
		return id == null ? null : id.toString();
	}

}
