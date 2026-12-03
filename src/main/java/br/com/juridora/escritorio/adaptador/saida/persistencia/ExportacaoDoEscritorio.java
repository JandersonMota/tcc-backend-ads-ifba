package br.com.juridora.escritorio.adaptador.saida.persistencia;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.FonteDeExportacao;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.infraestrutura.exportacao.LeitorDeTabelas;
import org.springframework.stereotype.Component;

/** O escritório no backup e na exportação (HU35). */
@Component
class ExportacaoDoEscritorio implements FonteDeExportacao {

	private final LeitorDeTabelas leitor;

	ExportacaoDoEscritorio(LeitorDeTabelas leitor) {
		this.leitor = leitor;
	}

	@Override
	public ConjuntoDeDados conjunto() {
		return ConjuntoDeDados.ESCRITORIO;
	}

	@Override
	public void exportar(SaidaDaExportacao saida) {
		leitor.exportarEscritorio(saida, conjunto());
	}

}
