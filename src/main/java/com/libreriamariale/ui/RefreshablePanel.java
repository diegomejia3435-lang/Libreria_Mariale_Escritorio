package com.libreriamariale.ui;

import javax.swing.JTextField;

public interface RefreshablePanel {
    void refresh();

    default JTextField getSearchField() {
        return null;
    }
}
