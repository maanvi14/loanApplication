package com.example.loanapplication.client;

import com.example.loanapplication.config.UserServiceClientConfig;
import com.example.loanapplication.loan.exception.ApplicantNotFoundException;
import com.example.loanapplication.loan.exception.UserServiceUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertThrows;

class UserServiceClientTest {
    private HttpServer server;
    private UserServiceClient client;

    @BeforeEach
    void startStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        client = new UserServiceClient(new UserServiceClientConfig().userServiceRestClient(baseUrl));
    }

    @AfterEach
    void stopStub() {
        server.stop(0);
    }

    @Test
    void mapsNotFoundResponse() {
        server.createContext("/users/1", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        assertThrows(ApplicantNotFoundException.class, () -> client.getUserById(1L));
    }

    @Test
    void mapsServerErrorResponse() {
        server.createContext("/users/1", exchange -> {
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });
        assertThrows(UserServiceUnavailableException.class, () -> client.getUserById(1L));
    }

    @Test
    void mapsReadTimeout() {
        server.createContext("/users/1", exchange -> {
            try {
                Thread.sleep(4_000);
                exchange.sendResponseHeaders(200, -1);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } catch (IOException ignored) {
                // Client has already timed out and closed its side of the connection.
            } finally {
                exchange.close();
            }
        });
        assertThrows(UserServiceUnavailableException.class, () -> client.getUserById(1L));
    }
}
