package br.com.juridora.identidade.adaptador.saida.persistencia;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.FonteDeExportacao;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.infraestrutura.exportacao.LeitorDeTabelas;
import org.springframework.stereotype.Component;

/**
 * Os usuários no backup e na exportação (HU35), sem o hash da senha nem o controle de sessões.
 */
@Component
class ExportacaoDosUsuarios implements FonteDeExportacao {

	private final LeitorDeTabelas leitor;

	ExportacaoDosUsuarios(LeitorDeTabelas leitor) {
		this.leitor = leitor;
	}

	@Override
	public ConjuntoDeDados conjunto() {
		return ConjuntoDeDados.USUARIOS;
	}

	@Override
	public void exportar(SaidaDaExportacao saida) {
		leitor.exportar(saida, conjunto(), "usuario", "created_at, id", "senha_hash", "sessoes_validas_desde");
	}

}
