package robotanarchy;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class VentanaPrincipal extends JFrame {
    private MenuPanel menu;
    private GamePanel juego;

    public VentanaPrincipal() {
        setTitle("Robot Anarchy");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        setLayout(new CardLayout());
        menu = new MenuPanel(this);
        juego = new GamePanel(this);
        add(menu, "menu");
        add(juego, "game");
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public void mostrarJuego() {
        ((CardLayout)getContentPane().getLayout()).show(getContentPane(), "game");
        juego.requestFocusInWindow();
        juego.startGame();
    }

    public void mostrarMenu() {
        juego.stopGame();
        ((CardLayout)getContentPane().getLayout()).show(getContentPane(), "menu");
    }
}
