package com.moraes.mods;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import java.io.DataOutputStream;

public class RioRiseAutoNavigator {

    private final Context context;
    private boolean running = false;
    private boolean hasRoot = false;
    private Process suProcess;
    private DataOutputStream suOut;

    // Coordenadas calibráveis (salvas pelo painel)
    private float btnDescerX = 0.885f, btnDescerY = 0.480f;
    private float btnEntregarX = 0.500f, btnEntregarY = 0.650f;
    private float btnSubirX = 0.860f, btnSubirY = 0.580f;

    // Controle anti-batida
    private int lastMapHash = 0;
    private long lastMoveTime = 0;

    public RioRiseAutoNavigator(Context context) {
        this.context = context;
        carregarCalibracao();
        verificarRoot();
    }

    // 1. Detecta automaticamente se o celular/tela virtual tem Root
    private void verificarRoot() {
        try {
            suProcess = Runtime.getRuntime().exec("su");
            suOut = new DataOutputStream(suProcess.getOutputStream());
            suOut.writeBytes("id\n");
            suOut.flush();
            hasRoot = true;
        } catch (Exception e) {
            hasRoot = false;
        }
    }

    private void carregarCalibracao() {
        SharedPreferences sp = context.getSharedPreferences("farm_cfg", Context.MODE_PRIVATE);
        btnDescerX = sp.getFloat("descer_x", 0.885f);
        btnDescerY = sp.getFloat("descer_y", 0.480f);
        btnEntregarX = sp.getFloat("entregar_x", 0.500f);
        btnEntregarY = sp.getFloat("entregar_y", 0.650f);
        btnSubirX = sp.getFloat("subir_x", 0.860f);
        btnSubirY = sp.getFloat("subir_y", 0.580f);
    }

    public void start() {
        running = true;
        lastMoveTime = System.currentTimeMillis();
    }

    public void stop() {
        running = false;
    }

    // 2. Método principal chamado a cada frame capturado pelo MediaProjection
    public void processFrame(Bitmap screen) {
        if (!running || screen == null) return;

        int w = screen.getWidth();
        int h = screen.getHeight();

        // Verifica se está em cima da moto (botão acelerar visível em 87.5%, 79%)
        if (!isMotorbikeActive(screen, w, h)) {
            sleep(2000);
            tap(btnSubirX * w, btnSubirY * h);
            sleep(2000);
            return;
        }

        // Analisa o minimapa (X: 4% a 18%, Y: 5% a 17%)
        int[] gpsStatus = analyzeMinimap(screen, w, h);
        int direction = gpsStatus[0]; // -1 = esquerda, 0 = reto, 1 = direita
        boolean arrived = gpsStatus[1] == 1;

        // Se chegou no ícone amarelo do checkpoint -> Executa rotina de entrega
        if (arrived) {
            executarCicloEntrega(w, h);
            return;
        }

        // Checagem anti-batida (se o minimapa não mudou em 2.5 segundos)
        int currentHash = getMinimapHash(screen, w, h);
        if (currentHash == lastMapHash) {
            if (System.currentTimeMillis() - lastMoveTime > 2500) {
                // Dá ré por 1 segundo e vira
                holdTouch(0.765f * w, 0.820f * h, 1000);
                swipe(0.165f * w, 0.735f * h, 0.240f * w, 0.735f * h, 400);
                lastMoveTime = System.currentTimeMillis();
                return;
            }
        } else {
            lastMapHash = currentHash;
            lastMoveTime = System.currentTimeMillis();
        }

        // Pilotagem Segura (sem cair da moto)
        if (direction == 0) {
            // Reta: acelera pulsado (250ms aperta, 250ms solta)
            holdTouch(0.875f * w, 0.790f * h, 250);
            sleep(250);
        } else {
            // Curva: freia 150ms antes e vira o analógico
            holdTouch(0.765f * w, 0.820f * h, 150);
            float targetX = (direction == -1) ? 0.090f * w : 0.240f * w;
            swipe(0.165f * w, 0.735f * h, targetX, 0.735f * h, 300);
        }
    }

    // 3. Ciclo completo ao chegar no destino: Desce -> Entrega -> Volta -> Continua
    private void executarCicloEntrega(int w, int h) {
        // Freia totalmente e desce da moto
        holdTouch(0.765f * w, 0.820f * h, 1000);
        tap(btnDescerX * w, btnDescerY * h);
        sleep(1500);

        // Anda até a porta da casa (analógico a pé para cima)
        swipe(0.165f * w, 0.735f * h, 0.165f * w, 0.620f * h, 1200);

        // Clica 2 vezes no botão entregar
        tap(btnEntregarX * w, btnEntregarY * h);
        sleep(500);
        tap(btnEntregarX * w, btnEntregarY * h);
        sleep(1500);

        // Volta para a moto (analógico a pé para baixo)
        swipe(0.165f * w, 0.735f * h, 0.165f * w, 0.850f * h, 1300);

        // Sobe na moto novamente
        tap(btnSubirX * w, btnSubirY * h);
        sleep(2000);
    }

    // Lê a linha vermelha do GPS e o ponto amarelo do checkpoint no minimapa
    private int[] analyzeMinimap(Bitmap screen, int w, int h) {
        int startX = (int) (w * 0.04f);
        int endX = (int) (w * 0.18f);
        int startY = (int) (h * 0.05f);
        int endY = (int) (h * 0.17f);
        int centerX = (int) (w * 0.112f);

        long sumRedX = 0;
        int redCount = 0;
        int yellowCount = 0;

        for (int x = startX; x < endX; x += 2) {
            for (int y = startY; y < endY; y += 2) {
                int p = screen.getPixel(x, y);
                int r = (p >> 16) & 0xff;
                int g = (p >> 8) & 0xff;
                int b = p & 0xff;

                // Linha vermelha da rota GPS
                if (r > 190 && g < 70 && b < 70) {
                    sumRedX += x;
                    redCount++;
                }
                // Ícone amarelo/laranja do destino
                if (r > 210 && g > 140 && b < 60) {
                    yellowCount++;
                }
            }
        }

        // Se a linha vermelha acabou e tem amarelo no centro -> Chegou!
        if (redCount < 15 && yellowCount > 10) {
            return new int[]{0, 1};
        }

        if (redCount == 0) return new int[]{0, 0};

        int avgX = (int) (sumRedX / redCount);
        int diff = avgX - centerX;

        if (diff < -15) return new int[]{-1, 0}; // Esquerda
        if (diff > 15) return new int[]{1, 0};   // Direita
        return new int[]{0, 0};                  // Reto
    }

    // Verifica se os controles da moto estão na tela
    private boolean isMotorbikeActive(Bitmap screen, int w, int h) {
        int p = screen.getPixel((int) (w * 0.875f), (int) (h * 0.790f));
        int r = (p >> 16) & 0xff;
        int g = (p >> 8) & 0xff;
        int b = p & 0xff;
        return (r > 80 && g > 80 && b > 80);
    }

    private int getMinimapHash(Bitmap screen, int w, int h) {
        return screen.getPixel((int) (w * 0.11f), (int) (h * 0.10f))
             + screen.getPixel((int) (w * 0.13f), (int) (h * 0.12f));
    }

    // 4. Camada híbrida de toque: Usa Root (su) se disponível, ou FarmAccess (Sem Root)
    private void tap(float x, float y) {
        if (hasRoot && suOut != null) {
            execRoot("input tap " + (int) x + " " + (int) y);
        } else {
            FarmAccess.click((int) x, (int) y);
        }
    }

    private void holdTouch(float x, float y, int durationMs) {
        swipe(x, y, x, y, durationMs);
    }

    private void swipe(float x1, float y1, float x2, float y2, int durationMs) {
        if (hasRoot && suOut != null) {
            execRoot("input swipe " + (int) x1 + " " + (int) y1 + " " + (int) x2 + " " + (int) y2 + " " + durationMs);
        } else {
            FarmAccess.swipe((int) x1, (int) y1, (int) x2, (int) y2, durationMs);
        }
    }

    private void execRoot(String cmd) {
        try {
            suOut.writeBytes(cmd + "\n");
            suOut.flush();
        } catch (Exception ignored) {}
    }

    private void sleep(int ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}
