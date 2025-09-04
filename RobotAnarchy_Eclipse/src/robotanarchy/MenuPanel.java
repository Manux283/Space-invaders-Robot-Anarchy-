package robotanarchy;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class MenuPanel extends JPanel {
    private VentanaPrincipal ventana;
    private Image fondo;
    private JButton btnJugar;
    private JToggleButton muteMusic, muteSfx;

    public MenuPanel(VentanaPrincipal v) {
        this.ventana = v;
        setPreferredSize(new Dimension(800,600));
        loadResources();
        setLayout(null);

        btnJugar = new JButton("JUGAR");
        btnJugar.setFont(new Font("Consolas", Font.BOLD, 28));
        btnJugar.setBounds(320, 300, 160, 60);
        btnJugar.addActionListener(e -> ventana.mostrarJuego());
        add(btnJugar);

        muteMusic = new JToggleButton("Música");
        muteMusic.setBounds(640, 20, 120, 34);
        muteMusic.addActionListener(e -> {
            SoundManager.setMusicOn(!muteMusic.isSelected());
        });
        add(muteMusic);

        muteSfx = new JToggleButton("SFX");
        muteSfx.setBounds(640, 60, 120, 34);
        muteSfx.addActionListener(e -> {
            SoundManager.setSfxOn(!muteSfx.isSelected());
        });
        add(muteSfx);

        // play menu music if available
        SoundManager.playMusic("assets/sonidos/musica_menu.wav", true);
    }

    private void loadResources() {
        try { fondo = Recursos.cargarImagen("assets/fondos/menu.png"); }
        catch (Exception e) { fondo = null; }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (fondo != null) g.drawImage(fondo, 0, 0, getWidth(), getHeight(), null);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Consolas", Font.BOLD, 56));
        g.drawString("ROBOT ANARCHY", 140, 120);
    }
}
