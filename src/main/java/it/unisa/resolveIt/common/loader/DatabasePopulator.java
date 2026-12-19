package it.unisa.resolveIt.common.loader;

import it.unisa.resolveIt.model.entity.Gestore;
import it.unisa.resolveIt.model.repository.GestoreRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

@Component //dice a Spring di caricare questa classe
public class DatabasePopulator implements CommandLineRunner {

    @Autowired
    private GestoreRepository gestoreRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String defaultMail="gestore@default.it";
    private static final String password = ("default");

    @Override
    public void run(String... args) throws Exception {
        if(!gestoreRepository.existsByEmail(defaultMail)){
            Gestore gestore = new Gestore();
            gestore.setEmail(defaultMail);
            gestore.setPassword(passwordEncoder.encode(password));
            gestoreRepository.save(gestore);
        }

    }
}