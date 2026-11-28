package br.com.juridora.compartilhado.infraestrutura;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Liga o {@code @Async} dos listeners de eventos de domínio (ADR-005, HU12): eles rodam depois
 * do commit, no executor de tarefas do Spring Boot ({@code spring.task.execution}), sem atrasar
 * nem desfazer a operação que publicou o evento. O que não terminar fica pendente no Event
 * Publication Registry e é reentregue ao reiniciar.
 */
@Configuration(proxyBeanMethods = false)
@EnableAsync
class AssincronoConfiguracao {

}
