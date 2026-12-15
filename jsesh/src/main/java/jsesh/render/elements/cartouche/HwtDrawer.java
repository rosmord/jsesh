/*
 * Copyright ou © ou Copr. Serge Rosmorduc (2004-2020) 
 * serge.rosmorduc@cnam.fr

 * Ce logiciel est régi par la licence CeCILL-C soumise au droit français et
 * respectant les principes de diffusion des logiciels libres : "http://www.cecill.info".

 * This software is governed by the CeCILL-C license 
 * under French law : "http://www.cecill.info". 
 */
package jsesh.render.elements.cartouche;

import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;

import jsesh.render.style.CartoucheSizeHelper;
import jsesh.render.style.GeometrySpecification;
import jsesh.render.style.JSeshStyle;
import jsesh.sharedvocabulary.CartouchePart;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.model.Cartouche;
import jsesh.render.view.MDCView;
/**
 * A drawer for Hwt-signs.
 *
 * @author rosmord
 */
class HwtDrawer extends AbstractCartoucheDrawer {

    public HwtDrawer(JSeshStyle jseshStyle, TextDirection currentTextDirection, TextOrientation currentTextOrientation, MDCView currentView, Graphics2D g) {
        super(jseshStyle, currentTextDirection, currentTextOrientation, currentView, g);
    }

    @Override
    public void drawHorizontal(Cartouche cartouche) {
        GeometrySpecification geometry = jseshStyle.geometry();
        Stroke s = geometry.cartoucheStroke();
        double w1, w2;
        // The kind of elements found left and right of the cartouche.

        CartouchePart leftElement, rightElement;

        if (currentTextDirection.isLeftToRight()) {
            leftElement = cartouche.getStartPart();
            rightElement = cartouche.getEndPart();
        } else {
            leftElement = cartouche.getEndPart();
            rightElement = cartouche.getStartPart();
        }

        double squareSize = CartoucheSizeHelper.hwtSquareSize(jseshStyle, cartouche.getHwtSquarePercent(),
                currentView.getHeight());
        // Compute horizontal space before and after the cartouche's body :
        w1 = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle,
                cartouche.getType(), leftElement, squareSize);
        w2 = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle,
                cartouche.getType(), rightElement, squareSize);

        // Half line width : allows to have a close bounding box.
        double dy = geometry.cartoucheLineWidth() / 2.0;
        double dx = geometry.cartoucheLineWidth() / 2.0;

        // The respective limits of this cartouche's parts.
        //
        // start p1------p3 end
        //   
        // p2------p4
        // <....>
        // w1 w2
        //
        Point2D.Double p1, p2, p3, p4;

        p1 = new Point2D.Double(w1, dy);
        p2 = new Point2D.Double(w1, currentView.getHeight() - dy);
        p3 = new Point2D.Double(currentView.getWidth() - w2, +dy);
        p4 = new Point2D.Double(currentView.getWidth() - w2, currentView
                .getHeight()
                - dy);

        g.setStroke(s);
        // Start
        if (leftElement != CartouchePart.NONE) {

            Point2D pa = new Point2D.Double(dx, dy);
            Point2D pb = new Point2D.Double(dx, currentView.getHeight() - dy);
            drawHutEnd(leftElement, squareSize, pa, pb, p1, p2);

        }
        // Middle part.

        g.draw(new Line2D.Double(p1, p3));
        g.draw(new Line2D.Double(p2, p4));

        // End
        if (rightElement != CartouchePart.NONE) {

            Point2D pa = new Point2D.Double(currentView.getWidth() - dx, dy);
            Point2D pb = new Point2D.Double(currentView.getWidth() - dx,
                    currentView.getHeight() - dy);
            drawHutEnd(rightElement, squareSize, pa, pb, p3, p4);
        }
    }

    @Override
    public void drawVertical(Cartouche cartouche) {
        GeometrySpecification geometry = jseshStyle.geometry();
        Stroke s = geometry.cartoucheStroke();
        double w1, w2;
        double squareSize = CartoucheSizeHelper.hwtSquareSize(jseshStyle, cartouche.getHwtSquarePercent(),
                currentView.getWidth());
        // Compute vertical space before and after the cartouche's body :
        w1 = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle,
                cartouche.getType(), cartouche.getStartPart(), squareSize);
        w2 = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle,
                cartouche.getType(), cartouche.getEndPart(), squareSize);

        // Half line width : allows to have a close bounding box.
        double dy = geometry.cartoucheLineWidth() / 2.0;
        double dx = geometry.cartoucheLineWidth() / 2.0;

        Point2D.Double p1, p2, p3, p4;

        p1 = new Point2D.Double(currentView.getWidth() - dx, w1);
        p2 = new Point2D.Double(dx, w1);
        p3 = new Point2D.Double(currentView.getWidth() - dx, currentView
                .getHeight()
                - dy - w2);
        p4 = new Point2D.Double(dx, currentView.getHeight() - dy - w2);

       
        g.setStroke(s);
        // Start
        if (cartouche.getStartPart() != CartouchePart.NONE) {

            Point2D pa = new Point2D.Double(currentView.getWidth() - dx, dy);
            Point2D pb = new Point2D.Double(dx, dy);
            drawHutEnd(cartouche.getStartPart(), squareSize, pa, pb, p1, p2);

        }
        // Middle part.

        g.draw(new Line2D.Double(p1, p3));
        g.draw(new Line2D.Double(p2, p4));

        // End
        if (cartouche.getEndPart() != CartouchePart.NONE) {

            Point2D pb = new Point2D.Double(dx, currentView.getHeight() - dy);
            Point2D pa = new Point2D.Double(currentView.getWidth() - dx,
                    currentView.getHeight() - dy);
            drawHutEnd(cartouche.getEndPart(), squareSize, pa, pb, p3, p4);
        }
        // end
    }

   
}
