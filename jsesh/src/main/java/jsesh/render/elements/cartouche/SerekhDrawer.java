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
 * A drawer for Serekh.
 *
 * @author rosmord
 */
class SerekhDrawer extends AbstractCartoucheDrawer {

    public SerekhDrawer(JSeshStyle jseshStyle, TextDirection currentTextDirection, TextOrientation currentTextOrientation, MDCView currentView, Graphics2D g) {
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

        // Compute horizontal space before and after the cartouche's body :
        w1 = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle,
                cartouche.getType(), leftElement);
        w2 = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle,
                cartouche.getType(), rightElement);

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
            if (leftElement == CartouchePart.FIRST) {
                drawHutEnd(leftElement, jseshStyle.geometry().hwtSquareSize(), pa, pb, p1, p2);
            } else {
                drawSerekhEnd(p1, p2, pa, pb);
            }

        }
        // Middle part.

        g.draw(new Line2D.Double(p1, p3));
        g.draw(new Line2D.Double(p2, p4));

        // End
        if (rightElement != CartouchePart.NONE) {

            Point2D pa = new Point2D.Double(currentView.getWidth() - dx, dy);
            Point2D pb = new Point2D.Double(currentView.getWidth() - dx,
                    currentView.getHeight() - dy);

            if (rightElement == CartouchePart.FIRST) {
                drawHutEnd(rightElement, jseshStyle.geometry().hwtSquareSize(), pa, pb, p3, p4);
            } else {
                drawSerekhEnd(p3, p4, pa, pb);
            }

        }
        // end    
    }

    @Override
    public void drawVertical(Cartouche cartouche) {
        GeometrySpecification geometry = jseshStyle.geometry();
        Stroke s = geometry.cartoucheStroke();
        /*
		 * double w1 = drawingSpecifications.getCartoucheStartWidth(c.getType(),
		 * c .getStartPart()); double w2 =
		 * drawingSpecifications.getCartoucheEndWidth(c.getType(), c
		 * .getEndPart());
         */
        double w1, w2;

        if (currentTextDirection.isLeftToRight()) {
        } else {
        }

        // Compute vertical space before and after the cartouche's body :
        w1 = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle,
                cartouche.getType(), cartouche.getStartPart());
        w2 = CartoucheSizeHelper.computeCartouchePartLength(jseshStyle,
                cartouche.getType(), cartouche.getEndPart());

        // Half line width : allows to have a close bounding box.
        double dy = geometry.cartoucheLineWidth() / 2.0;
        double dx = geometry.cartoucheLineWidth() / 2.0;

        // The respective limits of this cartouche's parts.
        //
        // w1 |
        // |
        // p2 p1
        // ...
        // p4 p3
        // |
        // w2|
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

            Point2D pb = new Point2D.Double(dx, dy);
            Point2D pa = new Point2D.Double(currentView.getWidth() - dx, dy);
            if (cartouche.getStartPart() == CartouchePart.FIRST) {
                drawHutEnd(CartouchePart.FIRST, jseshStyle.geometry().hwtSquareSize(), pa, pb, p1, p2);
            } else {
                drawSerekhEnd(p1, p2, pa, pb);
            }

        }
        // Middle part.

        g.draw(new Line2D.Double(p1, p3));
        g.draw(new Line2D.Double(p2, p4));

        // End
        if (cartouche.getEndPart() != CartouchePart.NONE) {

            Point2D pb = new Point2D.Double(dx, currentView.getHeight() - dy);
            Point2D pa = new Point2D.Double(currentView.getWidth() - dx,
                    currentView.getHeight() - dy);

            if (cartouche.getEndPart() == CartouchePart.FIRST) {
                drawHutEnd(CartouchePart.FIRST, jseshStyle.geometry().hwtSquareSize(), pa, pb, p3, p4);
            } else {
                drawSerekhEnd(p3, p4, pa, pb);
            }

        }
        // end
    }

    /**
     * Draws the "palace facade" part of an serekh. For horizontal serekh :
     *
     * @param p1 top corner for the text part of the serekh
     * @param p2 bottom corner of the text
     * @param pa top corner of the end of the palace facade
     * @param pb bottom corner of the end of the palace facade
     */
    private void drawSerekhEnd(Point2D p1, Point2D p2, Point2D pa, Point2D pb) {
        GeometrySpecification geometry = jseshStyle.geometry();
        if (currentTextOrientation.isHorizontal()) {
            // The width of this part :
            double dx = pa.getX() - p1.getX();
            double dy = p2.getY() - p1.getY();
            // vertical lines positions (corniches)
            double line1x = p1.getX() + dx * 0.1;
            double line2x = p1.getX() + dx * 0.3;
            double line3x = p1.getX() + dx * 0.4;

            g.draw(new Line2D.Double(p1, pa));
            g.draw(new Line2D.Double(p2, pb));
            g.draw(new Line2D.Double(line1x, p1.getY(), line1x, p2.getY()));

            g.setStroke(geometry.fineStroke());
            g.draw(new Line2D.Double(line2x, p1.getY(), line2x, p2.getY()));
            g.draw(new Line2D.Double(line3x, p1.getY(), line3x, p2.getY()));

            // Vertical positions for inner lines :
            g.setStroke(geometry.fineStroke());

            // recesses
            // inner recesses
            double recessX = p1.getX() + dx * 0.5;

            for (int i = 1; i < 10; i += 3) {
                double posy1 = p1.getY() + 0.1 * dy * i;
                double posy2 = p1.getY() + 0.1 * dy * (i + 1);
                double posy3 = p1.getY() + 0.1 * dy * (i + 2);
                double endX = pa.getX();

                g.draw(new Line2D.Double(recessX, posy1, endX, posy1));
                g.draw(new Line2D.Double(recessX, posy3, endX, posy3));
                g.draw(new Line2D.Double(recessX, posy1, recessX, posy3));

                double innerX = recessX + 0.2 * (endX - recessX);
                g.draw(new Line2D.Double(innerX, posy2, endX, posy2));
            }
        } // TODO : find a more general mecanism to accomodate line and column
        // serekh without code near-duplication.
        else {
            // Usual disposition in columns :
            // p1...p2
            // pa...pb
            double dx = p2.getX() - p1.getX();
            double dy = pa.getY() - p1.getY();

            // horizontal lines positions (corniches)
            double line1y = p1.getY() + dy * 0.1;
            double line2y = p1.getY() + dy * 0.3;
            double line3y = p1.getY() + dy * 0.4;

            g.draw(new Line2D.Double(p1, pa));
            g.draw(new Line2D.Double(p2, pb));

            g.draw(new Line2D.Double(p1.getX(), line1y, p2.getX(), line1y));

            g.setStroke(geometry.fineStroke());
            g.draw(new Line2D.Double(p1.getX(), line2y, p2.getX(), line2y));
            g.draw(new Line2D.Double(p1.getX(), line3y, p2.getX(), line3y));

            g.setStroke(geometry.fineStroke());

            // recesses
            // inner recesses base line
            double recessY = p1.getY() + dy * 0.5;
            double endY = pa.getY();

            for (int i = 1; i < 10; i += 3) {
                double posx1 = p1.getX() + 0.1 * dx * i;
                double posx2 = p1.getX() + 0.1 * dx * (i + 1);
                double posx3 = p1.getX() + 0.1 * dx * (i + 2);

                g.draw(new Line2D.Double(posx1, recessY, posx1, endY));
                g.draw(new Line2D.Double(posx3, recessY, posx3, endY));
                g.draw(new Line2D.Double(posx1, recessY, posx3, recessY));

                double innerY = recessY + 0.2 * (endY - recessY);
                g.draw(new Line2D.Double(posx2, innerY, posx2, endY));
            }

        }
        g.setStroke(geometry.cartoucheStroke());

    }
}
