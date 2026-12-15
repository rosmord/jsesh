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
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;

import jsesh.render.style.JSeshStyle;
import jsesh.sharedvocabulary.CartouchePart;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.model.Cartouche;
import jsesh.render.view.MDCView;

/**
 * Base class for implementing drawers.
 *
 * @author rosmord
 */
abstract class AbstractCartoucheDrawer {

    // preferences
    protected final JSeshStyle jseshStyle;
    // arguments
    protected final TextDirection currentTextDirection;
    protected final TextOrientation currentTextOrientation;
    // technical
    protected final MDCView currentView;
    protected final Graphics2D g;

    public AbstractCartoucheDrawer(JSeshStyle jSeshStyle, TextDirection currentTextDirection, TextOrientation currentTextOrientation, MDCView currentView, Graphics2D g) {
        this.jseshStyle = jSeshStyle;
        this.currentTextDirection = currentTextDirection;
        this.currentTextOrientation = currentTextOrientation;
        this.currentView = currentView;
        this.g = g;
    }

    public abstract void drawHorizontal(Cartouche cartouche);

    public abstract void drawVertical(Cartouche cartouche);

    /**
     * Draws a Hwt ending, or, in any case, a square ending (which can be used
     * in a serekh too).
     *
     * @param part the part code (as of MdC).
     * @param squareLength the size of the square.
     * @param pa
     * @param pb
     * @param p1
     * @param p2
     */
    protected void drawHutEnd(CartouchePart part, double squareLength, Point2D pa, Point2D pb, Point2D p1,
            Point2D p2) {
        if (part != CartouchePart.NONE) {
            /**
             * Orientation to use for the inner square.
             */
            int xSign = 1;
            int ySign = 1;
            g.draw(new Line2D.Double(pa, pb));
            g.draw(new Line2D.Double(pa, p1));
            g.draw(new Line2D.Double(pb, p2));

            // squareSize is either negative or positive :
            // it's positive for start of hut-sign, and negative for end.
            double squareSize = squareLength
                    - jseshStyle.geometry().cartoucheLineWidth() / 2.0;

            if (currentTextOrientation.isHorizontal()) {
                if (p1.getX() < pa.getX()) {
                    xSign = -1;
                }
            } else {
                if (pa.getX() < pb.getX()) {
                    xSign = -1;
                }
                if (p1.getY() > pa.getY()) {
                    ySign = -1;
                }
                // For vertical text, the sides p1-pa and p2-pb have no
                // relationship with the
                // actual text orientation. We fix this here.
                if (!currentTextDirection.isLeftToRight()) {
                    if (part == CartouchePart.SECOND) {
                        part = CartouchePart.THIRD;
                    } else if (part == CartouchePart.THIRD) {
                        part = CartouchePart.SECOND;
                    }
                }

            }

            switch (part) {
                // square on the pb-p2 side.
                case SECOND: {
                    Point2D pca, pc, pcb;
                    if (currentTextOrientation.isHorizontal()) {
                        // point on the vertical line
                        pca = new Point2D.Double(pb.getX(), pb.getY() - squareSize);
                        // point on the horizontal line
                        pcb = new Point2D.Double(pb.getX() + xSign * squareSize, pb
                                .getY());
                        // square corner
                        pc = new Point2D.Double(pb.getX() + xSign * squareSize, pb
                                .getY()
                                - squareSize);
                    } else { // In Left-to-right columns : square to the left (to
                        // the right in R2L).
                        pca = new Point2D.Double(pb.getX(), pb.getY() - squareSize
                                * ySign);
                        pcb = new Point2D.Double(pb.getX() + xSign * squareSize, pb
                                .getY());
                        pc = new Point2D.Double(pb.getX() + xSign * squareSize, pb
                                .getY()
                                - squareSize * ySign);
                    }
                    g.draw(new Line2D.Double(pca, pc));
                    g.draw(new Line2D.Double(pc, pcb));
                }
                break;
                case THIRD: { // square on the pa-p1 side.
                    Point2D pca, pc, pcb;
                    if (currentTextOrientation.isHorizontal()) {
                        pca = new Point2D.Double(pa.getX(), pa.getY() + squareSize);
                        pcb = new Point2D.Double(pa.getX() + xSign * squareSize, pa
                                .getY());
                        pc = new Point2D.Double(pa.getX() + xSign * squareSize, p1
                                .getY()
                                + squareSize);
                    } else {
                        pca = new Point2D.Double(pa.getX(), pa.getY() - squareSize
                                * ySign);
                        pcb = new Point2D.Double(pa.getX() - xSign * squareSize, pa
                                .getY());
                        pc = new Point2D.Double(pa.getX() - xSign * squareSize, pa
                                .getY()
                                - squareSize * ySign);
                    }
                    g.draw(new Line2D.Double(pca, pc));
                    g.draw(new Line2D.Double(pc, pcb));
                }
                break;
                default:
                    break;
            }
        }
    }

}
