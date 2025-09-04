package robotanarchy;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferStrategy;
import java.util.*;
import java.util.List;

public class GamePanel extends Canvas implements Runnable {
    public static final int WIDTH = 800, HEIGHT = 600;
    private Thread thread;
    private boolean running = false;
    private VentanaPrincipal ventana;

    private Jugador jugador;
    private List<Enemigo> enemigos = new ArrayList<>();
    private List<Disparo> disparos = new ArrayList<>();

    private Image fondo;
    private int nivel = 0;
    private int puntos = 0;

    private boolean musicStarted = false;

    public GamePanel(VentanaPrincipal v) {
        this.ventana = v;
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setIgnoreRepaint(true);
        loadResources();
        initInput();
        resetGame();
    }

    private void loadResources() {
        fondo = Recursos.cargarImagen("assets/fondos/galaxia.png");
    }

    private void initInput() {
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_LEFT) jugador.izquierda = true;
                if (e.getKeyCode() == KeyEvent.VK_RIGHT) jugador.derecha = true;
                if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                    Disparo d = jugador.disparar();
                    if (d != null) {
                        disparos.add(d);
                        SoundManager.playSfx("assets/sonidos/disparo.wav");
                    }
                }
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) ventana.mostrarMenu();
            }
            @Override public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_LEFT) jugador.izquierda = false;
                if (e.getKeyCode() == KeyEvent.VK_RIGHT) jugador.derecha = false;
            }
        });
        setFocusable(true);
        requestFocus();
    }

    private void resetGame() {
        puntos = 0;
        nivel = 0;
        jugador = new Jugador(WIDTH/2 - 25, HEIGHT - 70);
        disparos.clear();
        cargarNivel(nivel);
    }

    private void cargarNivel(int idx) {
        enemigos.clear();
        List<Niveles.ConfigNivel> lvls = Niveles.niveles();
        if (idx >= lvls.size()) idx = 0;
        Niveles.ConfigNivel cfg = lvls.get(idx);
        int marginX = 60, marginY = 60, sepX = 56, sepY = 44;
        for (int r=0;r<cfg.filas;r++) {
            for (int c=0;c<cfg.cols;c++) {
                Enemigo e = new Enemigo(marginX + c*sepX, marginY + r*sepY, cfg.tipo, cfg.vidasEnemigo);
                e.objetivoX = e.x;
                enemigos.add(e);
            }
        }
    }

    public void startGame() {
        if (running) return;
        running = true;
        thread = new Thread(this);
        thread.start();
        if (!musicStarted) {
            SoundManager.playMusic("assets/sonidos/musica_juego.wav", true);
            musicStarted = true;
        }
        requestFocusInWindow();
    }

    public void stopGame() {
        running = false;
        musicStarted = false;
        SoundManager.stopMusic();
    }

    @Override
    public void run() {
        createBufferStrategy(2);
        BufferStrategy bs = getBufferStrategy();
        long last = System.nanoTime();
        double nsPerTick = 1000000000.0/60.0;
        double delta = 0;

        while (running) {
            long now = System.nanoTime();
            delta += (now - last)/nsPerTick;
            last = now;
            while (delta >= 1) {
                tick();
                delta -= 1;
            }
            render(bs);
            try { Thread.sleep(2); } catch (Exception e) {}
        }
    }

    private void tick() {
        jugador.tick();
        jugador.mover(WIDTH);

        // enemigos behavior
        boolean tocaBorde = false;
        int dir = Niveles.dirGlobal;
        for (Enemigo e : enemigos) {
            if (!e.viva) continue;
            if (e.enFormacion) {
                e.x += dir * e.velGrupo;
                if (e.x < 20 || e.x + e.w > WIDTH - 20) tocaBorde = true;
            } else {
                e.update();
            }
            // tiradores intentan disparar
            Disparo d = e.intentarDisparar();
            if (d != null) {
                disparos.add(d);
                SoundManager.playSfx("assets/sonidos/disparo_enemigo.wav");
            }
        }
        if (tocaBorde) {
            Niveles.dirGlobal *= -1;
            for (Enemigo e : enemigos) {
                if (e.viva && e.enFormacion) e.y += e.pasoBajada;
                if (e.y + e.h >= jugador.y) {
                    gameOver();
                }
            }
        }

        // mover disparos
        List<Disparo> vivos = new ArrayList<>();
        for (Disparo d : disparos) {
            d.update();
            if (d.y + d.h < 0 || d.y > HEIGHT) continue;
            vivos.add(d);
        }
        disparos = vivos;

        // colisiones
        List<Enemigo> muertos = new ArrayList<>();
        for (Disparo d : disparos) {
            if (d.delJugador) {
                for (Enemigo e : enemigos) {
                    if (!e.viva) continue;
                    if (d.getRect().intersects(e.getRect())) {
                        e.recibirDaño(1);
                        d.y = -9999;
                        SoundManager.playSfx(e.getSonidoMuerte());
                        if (!e.viva) {
                            muertos.add(e);
                            puntos += (e.tipo == Enemigo.NORMAL ? 10 : (e.tipo == Enemigo.KAMIKAZE ? 20 : 15));
                        }
                        break;
                    }
                }
            } else {
                if (d.getRect().intersects(jugador.getRect())) {
                    d.y = HEIGHT + 9999;
                    jugador.vidas--;
                    SoundManager.playSfx("assets/sonidos/impacto.wav");
                    if (jugador.vidas <= 0) gameOver();
                }
            }
        }
        enemigos.removeAll(muertos);

        boolean queda = false;
        for (Enemigo e : enemigos) if (e.viva) { queda = true; break; }
        if (!queda) {
            nivel++;
            cargarNivel(nivel);
        }
    }

    private void gameOver() {
        SoundManager.stopMusic();
        SoundManager.playSfx("assets/sonidos/gameover.wav");
        running = false;
        JOptionPane.showMessageDialog(this, "GAME OVER\nPuntos: " + puntos, "Fin", JOptionPane.INFORMATION_MESSAGE);
        ventana.mostrarMenu();
    }

    private void render(BufferStrategy bs) {
        Graphics2D g = (Graphics2D) bs.getDrawGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0,0,WIDTH,HEIGHT);
        if (fondo != null) g.drawImage(fondo, 0, 0, WIDTH, HEIGHT, null);

        // dibujar enemigos
        for (Enemigo e : enemigos) if (e.viva) e.dibujar(g);
        // disparos
        for (Disparo d : disparos) d.dibujar(g);
        // jugador
        jugador.dibujar(g);

        // HUD
        g.setColor(Color.WHITE);
        g.setFont(new Font("Consolas", Font.PLAIN, 18));
        g.drawString("Puntos: " + puntos, 20, 24);
        g.drawString("Vidas: " + jugador.vidas, 20, 46);
        g.drawString("Nivel: " + (nivel+1), 20, 68);

        g.dispose();
        bs.show();
    }
}
