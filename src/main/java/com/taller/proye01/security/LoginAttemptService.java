package com.taller.proye01.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class LoginAttemptService {

    public static final int MAX_INTENTOS = 10;
    public static final int MINUTOS_BLOQUEO = 10;

    private static final class RegistroIntentos {
        private int fallos;
        private Instant bloqueadoHasta;
    }

    private final Map<String, RegistroIntentos> intentosPorCorreo = new ConcurrentHashMap<>();

    public void verificarBloqueo(String correo) {
        RegistroIntentos registro = intentosPorCorreo.get(normalizar(correo));
        if (registro == null) {
            return;
        }

        synchronized (registro) {
            if (estaBloqueado(registro)) {
                lanzarBloqueo(registro);
            }
            limpiarBloqueoVencido(registro);
        }
    }

    public void registrarFallo(String correo) {
        String clave = normalizar(correo);
        RegistroIntentos registro = intentosPorCorreo.computeIfAbsent(clave, k -> new RegistroIntentos());

        synchronized (registro) {
            if (estaBloqueado(registro)) {
                lanzarBloqueo(registro);
            }

            limpiarBloqueoVencido(registro);
            registro.fallos++;

            if (registro.fallos >= MAX_INTENTOS) {
                registro.bloqueadoHasta = Instant.now().plus(MINUTOS_BLOQUEO, ChronoUnit.MINUTES);
                registro.fallos = 0;
                lanzarBloqueo(registro);
            }
        }
    }

    public void registrarExito(String correo) {
        intentosPorCorreo.remove(normalizar(correo));
    }

    private boolean estaBloqueado(RegistroIntentos registro) {
        return registro.bloqueadoHasta != null && Instant.now().isBefore(registro.bloqueadoHasta);
    }

    private void limpiarBloqueoVencido(RegistroIntentos registro) {
        if (registro.bloqueadoHasta != null && !Instant.now().isBefore(registro.bloqueadoHasta)) {
            registro.bloqueadoHasta = null;
            registro.fallos = 0;
        }
    }

    private void lanzarBloqueo(RegistroIntentos registro) {
        long segundosRestantes = Math.max(1, Instant.now().until(registro.bloqueadoHasta, ChronoUnit.SECONDS));
        long minutosRestantes = Math.max(1, (segundosRestantes + 59) / 60);
        throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Usuario bloqueado temporalmente por demasiados intentos fallidos. "
                        + "Intente nuevamente en " + minutosRestantes + " minuto(s)."
        );
    }

    private String normalizar(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase();
    }
}
