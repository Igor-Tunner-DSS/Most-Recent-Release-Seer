package com.seer.service;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@EnableWs
@Configuration
public class SOAPServer {
    private final String resourceFolderPath = "../../../../resources";

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcher(ApplicationContext context) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        servlet.setTransformWsdlLocations(true);
        return new ServletRegistrationBean<>(servlet, "/ws/*");
    }

    @Bean(name = "getReleases")
    public DefaultWsdl11Definition defaultWsdl11Definition(XsdSchema releaseSchema) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("releasesPort");
        wsdl.setLocationUri("/ws");
        wsdl.setSchema(releaseSchema);
        wsdl.setTargetNamespace("http://release.seer.com");
        return wsdl;
    }

    @Bean
    public XsdSchema releasesSchema() {
        return new SimpleXsdSchema(new ClassPathResource(resourceFolderPath + "/releases.xsd"));
    }
}