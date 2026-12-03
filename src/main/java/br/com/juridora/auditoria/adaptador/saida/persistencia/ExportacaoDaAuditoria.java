package br.com.juridora.auditoria.adaptador.saida.persistencia;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.FonteDeExportacao;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.infraestrutura.exportacao.LeitorDeTabelas;
import org.springframework.stereotype.Component;

/** O registro de auditoria no backup e na exportação (HU35). */
@Component
class ExportacaoDaAuditoria implements FonteDeExportacao {

	private final LeitorDeTabelas leitor;

	ExportacaoDaAuditoria(LeitorDeTabelas leitor) {
		this.leitor = leitor;
	}

	@Override
	public ConjuntoDeDados conjunto() {
		return ConjuntoDeDados.AUDITORIA;
	}

	@Override
	public void exportar(SaidaDaExportacao saida) {
		leitor.exportar(saida, conjunto(), "registro_auditoria", "ocorrido_em, id");
	}

}
