/*
 * Copyright ou © ou Copr. Serge Rosmorduc (2016) 
 * serge.rosmorduc@cnam.fr

 * Ce logiciel est un programme informatique servant à mettre en place 
 * une base de données linguistique pour l'égyptien ancien.

 * Ce logiciel est régi par la licence CeCILL soumise au droit français et
 * respectant les principes de diffusion des logiciels libres. Vous pouvez
 * utiliser, modifier et/ou redistribuer ce programme sous les conditions
 * de la licence [CeCILL|CeCILL-B|CeCILL-C] telle que diffusée par le CEA, le CNRS et l'INRIA 
 * sur le site "http://www.cecill.info".

 * En contrepartie de l'accessibilité au code source et des droits de copie,
 * de modification et de redistribution accordés par cette licence, il n'est
 * offert aux utilisateurs qu'une garantie limitée.  Pour les mêmes raisons,
 * seule une responsabilité restreinte pèse sur l'auteur du programme,  le
 * titulaire des droits patrimoniaux et les concédants successifs.

 * A cet égard  l'attention de l'utilisateur est attirée sur les risques
 * associés au chargement,  à l'utilisation,  à la modification et/ou au
 * développement et à la reproduction du logiciel par l'utilisateur étant 
 * donné sa spécificité de logiciel libre, qui peut le rendre complexe à 
 * manipuler et qui le réserve donc à des développeurs et des professionnels
 * avertis possédant  des  connaissances  informatiques approfondies.  Les
 * utilisateurs sont donc invités à charger  et  tester  l'adéquation  du
 * logiciel à leurs besoins dans des conditions permettant d'assurer la
 * sécurité de leurs systèmes et ou de leurs données et, plus généralement, 
 * à l'utiliser et l'exploiter dans les mêmes conditions de sécurité. 

 * Le fait que vous puissiez accéder à cet en-tête signifie que vous avez 
 * pris connaissance de la licence CeCILL, et que vous en avez accepté les
 * termes.
 */
package jsesh.appli.actions.edit;

import java.awt.event.ActionEvent;

import javax.swing.JFrame;

import jhd.applicationframework.app.Application;

import jsesh.document.MdCSearchQuery;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreApplicationAction;
import jsesh.search.clientApi.SearchTarget;
import jsesh.search.ui.JWildcardPanel;

/**
 * Find an element action.
 *
 * Simple search functionality for JSesh.
 *
 * @author rosmord
 */
public final class FindAction extends AbstractCoreApplicationAction {

    public static final String ID = "edit.find";

    private final JFrame frame;
    private final JWildcardPanel searchPanel;
    private final SearchTarget searchAdapter = new MyTarget();

    public FindAction(Application<JSeshView> app) {
        super(app);
        searchPanel = appCore().createSearchPanel(searchAdapter);
        frame = new JFrame();
        frame.add(searchPanel);
        frame.pack();
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (searchAdapter.isAvailable()) {
            frame.setVisible(true);
        }
    }

    private class MyTarget implements SearchTarget {

        @Override
        public boolean isAvailable() {
            return hasActiveView();
        }

        @Override
        public void doSearch(MdCSearchQuery query) {
            activeViewCore().ifPresent(v -> {
                v.doSearch(query);
            });
        }

        @Override
        public void nextSearch() {
            activeViewCore().ifPresent(v -> {
                v.nextSearch();
            });

        }
    }
}
