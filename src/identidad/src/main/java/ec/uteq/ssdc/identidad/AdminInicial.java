package ec.uteq.ssdc.identidad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Crea al arrancar el usuario de ADMIN_USUARIO / ADMIN_CLAVE si todavia no existe. */
@Component
public class AdminInicial implements ApplicationRunner {

    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder bcrypt;
    private final String usuario;
    private final String clave;

    public AdminInicial(UsuarioRepository usuarios, BCryptPasswordEncoder bcrypt,
                        @Value("${identidad.admin.usuario}") String usuario,
                        @Value("${identidad.admin.clave}") String clave) {
        this.usuarios = usuarios;
        this.bcrypt = bcrypt;
        this.usuario = usuario;
        this.clave = clave;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarios.findByUsuario(usuario).isEmpty()) {
            usuarios.save(new Usuario(usuario, bcrypt.encode(clave), "ADMINISTRADOR"));
        }
    }

    @Configuration
    static class ConfiguracionBcrypt {
        @Bean
        BCryptPasswordEncoder bcrypt() {
            return new BCryptPasswordEncoder();
        }
    }
}
