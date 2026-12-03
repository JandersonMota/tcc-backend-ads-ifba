package br.com.juridora.atividade.adaptador.saida.persistencia;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.FonteDeExportacao;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.infraestrutura.exportacao.LeitorDeTabelas;
import org.springframework.stereotype.Component;

/** As equipes, as atividades e os comentários no backup e na exportação (HU35). */
@Component
class ExportacaoDasAtividades implements FonteDeExportacao {

	private final LeitorDeTabelas leitor;

	ExportacaoDasAtividades(LeitorDeTabelas leitor) {
		this.leitor = leitor;
	}

	@Override
	public ConjuntoDeDados conjunto() {
		return ConjuntoDeDados.ATIVIDADES;
	}

	@Override
	public void exportar(SaidaDaExportacao saida) {
		leitor.exportar(saida, conjunto(), "equipe", "created_at, id");
		leitor.exportar(saida, conjunto(), "equipe_membro", "equipe_id, usuario_id");
		leitor.exportar(saida, conjunto(), "atividade", "created_at, id");
		leitor.exportar(saida, conjunto(), "atividade_comentario", "created_at, id");
	}

}
