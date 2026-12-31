package ec.edu.uce.hydrovolt.service.impl;

import org.springframework.web.client.ResourceAccessException;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

// Controla el tiempo de espera de las consultas climaticas.
final class EjecutorConsultaClimatica {

    private EjecutorConsultaClimatica() {
    }

    static <T> T ejecutar(
            Callable<T> consulta,
            int timeoutMs) {

        if (timeoutMs <= 0) {
            throw new IllegalArgumentException(
                    "El timeout debe ser mayor que cero"
            );
        }

        ExecutorService ejecutor =
                Executors.newVirtualThreadPerTaskExecutor();

        Future<T> tarea = null;

        long inicio = System.nanoTime();

        try {

            tarea = ejecutor.submit(consulta);

            long presupuesto =
                    TimeUnit.MILLISECONDS.toNanos(timeoutMs);

            long restante = presupuesto
                    - (System.nanoTime() - inicio);

            if (restante <= 0) {
                throw new TimeoutException(
                        "Tiempo de espera agotado"
                );
            }

            return tarea.get(
                    restante,
                    TimeUnit.NANOSECONDS
            );

        } catch (TimeoutException ex) {

            throw new ResourceAccessException(
                    "Tiempo global de consulta climatica agotado"
            );

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Consulta climatica interrumpida", ex
            );

        } catch (ExecutionException ex) {

            Throwable causa = ex.getCause();

            if (causa instanceof RuntimeException error) {
                throw error;
            }

            if (causa instanceof Error error) {
                throw error;
            }

            throw new IllegalStateException(
                    "Error ejecutando consulta climatica",
                    causa
            );

        } finally {

            if (tarea != null && !tarea.isDone()) {
                tarea.cancel(true);
            }

            ejecutor.shutdownNow();
        }
    }
}