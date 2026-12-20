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
package jsesh.document;

import java.util.List;

import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.model.MDCPosition;
import jsesh.model.HieroglyphicText;

/// Generic representation of search queries in JSesh.
///
/// @author rosmord
public interface MdCSearchQuery {

    /// Searches a text.
    ///
    /// @param items         the text to search.
    /// @param embeddedSigns the signs embedded in the text's document. A sign
    ///                      which declares a Gardiner equivalent ("variant of")
    ///                      is also found under that code: if `sign1` is a
    ///                      variant of `A5`, searching `i-A5` finds `i-sign1`.
    /// @return the positions of the matches, in document order. A position is
    ///         nested (see [MDCPosition#isTop()]) for a match in a zone or a
    ///         margin note.
    List<MDCPosition> doSearch(HieroglyphicText items, EmbeddedSignList embeddedSigns);

    /// Searches a text which has no embedded signs.
    default List<MDCPosition> doSearch(HieroglyphicText items) {
        return doSearch(items, new EmbeddedSignList());
    }
}
