package br.com.juridora.autorizacao.adaptador.saida.persistencia;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.FonteDeExportacao;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.infraestrutura.exportacao.LeitorDeTabelas;
import org.springframework.stereotype.Component;

/**
 * Os grupos, as permissões dos grupos e as permissões individuais no backup e na exportação
 * (HU35).
 */
@Component
class ExportacaoDosGrupos implements FonteDeExportacao {

	private final LeitorDeTabelas leitor;

	ExportacaoDosGrupos(LeitorDeTabelas leitor) {
		this.leitor = leitor;
	}

	@Override
	public ConjuntoDeDados conjunto() {
		return ConjuntoDeDados.USUARIOS;
	}

	@Override
	public void exportar(SaidaDaExportacao saida) {
		leitor.exportar(saida, conjunto(), "grupo", "created_at, id");
		leitor.exportar(saida, conjunto(), "grupo_permissao", "grupo_id, permissao");
		leitor.exportar(saida, conjunto(), "permissao_individual", "created_at, id");
	}

}
