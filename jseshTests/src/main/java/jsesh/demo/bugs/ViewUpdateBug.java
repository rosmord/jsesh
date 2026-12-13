
/*
 * Copyright ou © ou Copr. Serge Rosmorduc (2004-2020) 
 * serge.rosmorduc@cnam.fr

 * Ce logiciel est régi par la licence CeCILL-C soumise au droit français et
 * respectant les principes de diffusion des logiciels libres : "http://www.cecill.info".

 * This software is governed by the CeCILL-C license 
 * under French law : "http://www.cecill.info". 
 */
package jsesh.demo.bugs;

import java.awt.FlowLayout;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import jsesh.ui.editor.JMDCEditor;
import jsesh.model.Hieroglyph;
import jsesh.model.HieroglyphicText;

/**
 * A demo for a bug we have currently. It should move to a test file at some
 * point, but we need to isolate it first.
 *
 * (note to self... I can't remind what the problem was. It works correctly now)
 * Expected behaviour : 
 * @author rosmord
 */
public class ViewUpdateBug {

    JFrame frame;
    JMDCEditor editor;
    JButton replaceWithG1Button;

    public ViewUpdateBug() {
        frame = new JFrame("demo");
        editor = new JMDCEditor();
        replaceWithG1Button = new JButton("replace with B1 and insert A1");
        frame.setLayout(new FlowLayout());
        JScrollPane scroll = new JScrollPane(editor);
        scroll.setSize(400, 300);
        editor.setMDCText("i-w-A1-m-pr:Z1-k");

        frame.add(scroll);
        frame.add(replaceWithG1Button);
        frame.pack();
        frame.setVisible(true);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        
        replaceWithG1Button.addActionListener(e -> replace());
    }

    public void replace() {
        try {
            HieroglyphicText topItemList = new HieroglyphicText();
            topItemList.addTopItem(new Hieroglyph("A1").buildTopItem());
            editor.getWorkflow().getHieroglyphicTextModel().setHieroglyphicText(topItemList);
            editor.getWorkflow().cursorToEndOfLine();
            editor.getWorkflow().insertElement(new Hieroglyph("B1")); // g is some kind of element...
        } catch (Exception ex) {
            System.getLogger(ViewUpdateBug.class.getName()).log(Level.ERROR, "Unexpected error", ex);
        }

    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ViewUpdateBug());
    }
}
