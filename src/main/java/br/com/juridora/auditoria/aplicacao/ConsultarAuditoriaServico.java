package br.com.juridora.auditoria.aplicacao;

import br.com.juridora.auditoria.dominio.FiltroAuditoria;
import br.com.juridora.auditoria.dominio.RegistroAuditoria;
import br.com.juridora.auditoria.dominio.RegistroAuditoriaRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consulta do registro de auditoria do escritório do token (HU12, RF10). A permissão
 * ({@code AUDITORIA_VISUALIZAR}) é exigida no controller; o RLS garante que só aparecem os
 * registros do escritório (RN02).
 */
@Service
public class ConsultarAuditoriaServico {

	private final RegistroAuditoriaRepositorio registros;

	ConsultarAuditoriaServico(RegistroAuditoriaRepositorio registros) {
		this.registros = registros;
	}

	@Transactional(readOnly = true)
	public Page<RegistroAuditoria> consultar(FiltroAuditoria filtro, Pageable pagina) {
		return registros.consultar(filtro, pagina);
	}

}
