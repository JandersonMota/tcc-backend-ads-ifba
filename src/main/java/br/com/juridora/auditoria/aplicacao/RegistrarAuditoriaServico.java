package br.com.juridora.auditoria.aplicacao;

import br.com.juridora.auditoria.dominio.NovoRegistroAuditoria;
import br.com.juridora.auditoria.dominio.RegistroAuditoriaRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Grava um registro de auditoria (HU12, ADR-007). Chamado pelo listener de eventos, que já
 * definiu o tenant do evento antes desta transação abrir.
 */
@Service
public class RegistrarAuditoriaServico {

	private final RegistroAuditoriaRepositorio registros;

	RegistrarAuditoriaServico(RegistroAuditoriaRepositorio registros) {
		this.registros = registros;
	}

	@Transactional
	public void registrar(NovoRegistroAuditoria registro) {
		registros.registrar(registro);
	}

}
