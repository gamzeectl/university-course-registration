package com.group8.registration.soap;
import java.util.List;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.ws.config.annotation.*;
import org.springframework.ws.server.EndpointInterceptor;
import org.springframework.ws.soap.server.endpoint.interceptor.PayloadValidatingInterceptor;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.*;
@EnableWs
@Configuration
public class WebServiceConfig implements WsConfigurer {
    @Bean public ServletRegistrationBean<MessageDispatcherServlet> soapServlet(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        servlet.setTransformWsdlLocations(true);
        return new ServletRegistrationBean<>(servlet, "/ws/*");
    }
    @Bean public XsdSchema registrationSchema() { return new SimpleXsdSchema(new ClassPathResource("registration.xsd")); }
    @Bean(name="registration") public DefaultWsdl11Definition wsdl(XsdSchema schema) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("RegistrationPort"); wsdl.setLocationUri("/ws");
        wsdl.setTargetNamespace(SoapEndpoint.NS); wsdl.setSchema(schema); return wsdl;
    }
    @Bean public PayloadValidatingInterceptor payloadValidator() {
        PayloadValidatingInterceptor validator = new PayloadValidatingInterceptor();
        validator.setXsdSchema(registrationSchema()); validator.setValidateRequest(true); validator.setValidateResponse(true);
        return validator;
    }
    @Override public void addInterceptors(List<EndpointInterceptor> interceptors) {
        interceptors.add(payloadValidator());
    }
    @Bean public ApiService apiService(Ports.Catalog catalog, Ports.RegistrationPublisher publisher) {
        return new ApiService(catalog, publisher);
    }
    @Configuration @Profile("demo") @EnableScheduling
    static class DemoConfig {
        @Bean static DemoAdapters demoAdapters() { return new DemoAdapters(); }
        private final DemoAdapters adapters;
        DemoConfig(DemoAdapters adapters) { this.adapters = adapters; }
        @Scheduled(fixedDelay=500) public void process() { adapters.processNext(); }
    }
}
