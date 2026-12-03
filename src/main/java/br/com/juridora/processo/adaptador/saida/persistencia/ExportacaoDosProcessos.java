package br.com.juridora.processo.adaptador.saida.persistencia;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.FonteDeExportacao;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.infraestrutura.exportacao.LeitorDeTabelas;
import org.springframework.stereotype.Component;

/**
 * Os processos, os envolvidos, as partes, as movimentações, os prazos e as audiências no backup e
 * na exportação (HU35).
 */
@Component
class ExportacaoDosProcessos implements FonteDeExportacao {

	private final LeitorDeTabelas leitor;

	ExportacaoDosProcessos(LeitorDeTabelas leitor) {
		this.leitor = leitor;
	}

	@Override
	public ConjuntoDeDados conjunto() {
		return ConjuntoDeDados.PROCESSOS;
	}

	@Override
	public void exportar(SaidaDaExportacao saida) {
		leitor.exportar(saida, conjunto(), "processo", "created_at, id");
		leitor.exportar(saida, conjunto(), "processo_cliente", "processo_id, cliente_id");
		leitor.exportar(saida, conjunto(), "processo_advogado", "processo_id, usuario_id");
		leitor.exportar(saida, conjunto(), "parte", "created_at, id");
		leitor.exportar(saida, conjunto(), "movimentacao", "created_at, id");
		leitor.exportar(saida, conjunto(), "prazo", "created_at, id");
		leitor.exportar(saida, conjunto(), "audiencia", "created_at, id");
	}

}
