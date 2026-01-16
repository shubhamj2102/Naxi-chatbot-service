//package com.Nexustart.Naxi_chat_service.common.config;
//
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
//import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
//
//@Configuration
//public class WebConfig implements WebMvcConfigurer {
//
//    @Value("${file.upload-dir}")
//    private String uploadDir;
//
//    @Override
//    public void addResourceHandlers(ResourceHandlerRegistry registry) {
//        // We ensure the path ends with a slash and starts with 'file:'
//        String location = "file:" + uploadDir + "/";
//
//        registry.addResourceHandler("/api/v1/spotlights/videos/**")
//                .addResourceLocations(location)
//                .setCachePeriod(0); // Set to 0 during development so changes show instantly
//    }
//}