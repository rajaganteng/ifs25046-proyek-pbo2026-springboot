package org.delcom.ifs25046springbootbimbingan.config;

import org.delcom.ifs25046springbootbimbingan.adapter.ai.OpenAiThesisService;
import org.delcom.ifs25046springbootbimbingan.adapter.presenter.ThesisPresenter;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.JdbcBimbinganRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.JdbcRevisionTaskRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.JdbcThesisRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25046springbootbimbingan.adapter.repository.SchemaInitializer;
import org.delcom.ifs25046springbootbimbingan.adapter.storage.FileStorage;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IBimbinganRepository;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IPasswordHasher;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IRevisionTaskRepository;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IThesisAiService;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IThesisRepository;
import org.delcom.ifs25046springbootbimbingan.domain.repository.IUserRepository;
import org.delcom.ifs25046springbootbimbingan.framework.auth.BcryptPasswordHasher;
import org.delcom.ifs25046springbootbimbingan.usecase.AuthUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.BimbinganUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.RevisionTaskUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisAiUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.ThesisUseCase;
import org.delcom.ifs25046springbootbimbingan.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;

/** Composition root: merakit semua port, adapter, dan usecase. */
@Configuration
public class AppConfig {

    @Bean
    public IPasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public IThesisRepository thesisRepository(DataSource dataSource) {
        return new JdbcThesisRepository(dataSource);
    }

    @Bean
    public IBimbinganRepository bimbinganRepository(DataSource dataSource) {
        return new JdbcBimbinganRepository(dataSource);
    }

    @Bean
    public IRevisionTaskRepository revisionTaskRepository(DataSource dataSource) {
        return new JdbcRevisionTaskRepository(dataSource);
    }

    @Bean
    public IThesisAiService thesisAiService(
            @Value("${app.ai.endpoint:}") String endpoint,
            @Value("${app.ai.key:}") String key,
            @Value("${app.ai.model:}") String model) {
        return new OpenAiThesisService(endpoint, key, model);
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository, IPasswordHasher passwordHasher) {
        return new AuthUseCase(userRepository, passwordHasher);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository, IPasswordHasher passwordHasher) {
        return new UserUseCase(userRepository, passwordHasher);
    }

    @Bean
    public ThesisUseCase thesisUseCase(IThesisRepository thesisRepository, IBimbinganRepository bimbinganRepository) {
        return new ThesisUseCase(thesisRepository, bimbinganRepository);
    }

    @Bean
    public BimbinganUseCase bimbinganUseCase(IBimbinganRepository bimbinganRepository, ThesisUseCase thesisUseCase) {
        return new BimbinganUseCase(bimbinganRepository, thesisUseCase);
    }

    @Bean
    public RevisionTaskUseCase revisionTaskUseCase(IRevisionTaskRepository taskRepository, ThesisUseCase thesisUseCase) {
        return new RevisionTaskUseCase(taskRepository, thesisUseCase);
    }

    @Bean
    public ThesisAiUseCase thesisAiUseCase(IThesisAiService aiService, IRevisionTaskRepository taskRepository,
                                           IBimbinganRepository bimbinganRepository, ThesisUseCase thesisUseCase) {
        return new ThesisAiUseCase(aiService, taskRepository, bimbinganRepository, thesisUseCase);
    }

    @Bean
    public ThesisPresenter thesisPresenter() {
        return new ThesisPresenter();
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    @Bean
    public ApplicationRunner seedRootAdmin(
            AuthUseCase authUseCase,
            @Value("${app.root-username:admin}") String username,
            @Value("${app.root-password:admin12345}") String password) {
        return args -> authUseCase.ensureRootAdmin(username, password);
    }

    @Bean
    public WebMvcConfigurer uploadResourceConfigurer(FileStorage storage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                String location = storage.root().toUri().toString();
                registry.addResourceHandler("/uploads/**").addResourceLocations(location);
            }
        };
    }
}
