package br.com.juridora.financeiro.adaptador.saida.persistencia;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.FonteDeExportacao;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.infraestrutura.exportacao.LeitorDeTabelas;
import org.springframework.stereotype.Component;

/** O financeiro inteiro no backup e na exportação (HU35). */
@Component
class ExportacaoDoFinanceiro implements FonteDeExportacao {

	private final LeitorDeTabelas leitor;

	ExportacaoDoFinanceiro(LeitorDeTabelas leitor) {
		this.leitor = leitor;
	}

	@Override
	public ConjuntoDeDados conjunto() {
		return ConjuntoDeDados.FINANCEIRO;
	}

	@Override
	public void exportar(SaidaDaExportacao saida) {
		leitor.exportar(saida, conjunto(), "categoria", "created_at, id");
		leitor.exportar(saida, conjunto(), "centro_custo", "created_at, id");
		leitor.exportar(saida, conjunto(), "contrato", "created_at, id");
		leitor.exportar(saida, conjunto(), "honorario", "created_at, id");
		leitor.exportar(saida, conjunto(), "parcelamento", "created_at, id");
		leitor.exportar(saida, conjunto(), "conta_receber", "created_at, id");
		leitor.exportar(saida, conjunto(), "conta_pagar", "created_at, id");
		leitor.exportar(saida, conjunto(), "pagamento", "created_at, id");
		leitor.exportar(saida, conjunto(), "receita", "created_at, id");
		leitor.exportar(saida, conjunto(), "despesa", "created_at, id");
	}

}
