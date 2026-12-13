/*
Copyright Serge Rosmorduc
contributor(s) : Serge J. P. Thomas for the fonts
serge.rosmorduc@qenherkhopeshef.org

This software is a computer program whose purpose is to edit ancient egyptian hieroglyphic texts.

This software is governed by the CeCILL license under French law and
abiding by the rules of distribution of free software.  You can  use, 
modify and/ or redistribute the software under the terms of the CeCILL
license as circulated by CEA, CNRS and INRIA at the following URL
"http://www.cecill.info". 

As a counterpart to the access to the source code and  rights to copy,
modify and redistribute granted by the license, users are provided only
with a limited warranty  and the software's author,  the holder of the
economic rights,  and the successive licensors  have only  limited
liability. 

In this respect, the user's attention is drawn to the risks associated
with loading,  using,  modifying and/or developing or reproducing the
software by the user in light of its specific status of free software,
that may mean  that it is complicated to manipulate,  and  that  also
therefore means  that it is reserved for developers  and  experienced
professionals having in-depth computer knowledge. Users are therefore
encouraged to load and test the software's suitability as regards their
requirements in conditions enabling the security of their systems and/or 
data to be ensured and,  more generally, to use and operate it in the 
same conditions as regards security. 

The fact that you are presently reading this means that you have had
knowledge of the CeCILL license and that you accept its terms.
 */
package jsesh.appli;

import java.lang.reflect.InvocationTargetException;

import jsesh.appli.logging.EventDispatchWatchdog;
import jsesh.appli.logging.JSeshLogging;
import jsesh.appli.preferences.application.model.ApplicationUIPreferences;

/**
 * Main class.
 *
 * <p> Simplified main class for convenience. It's only a main.
 * @author Serge Rosmorduc.
 * @version $Id: JSeshMain.java 604 2010-01-09 12:00:29Z rawcoder $
 */
public class Main {

    public static void main(String[] args)
            throws InvocationTargetException, ClassNotFoundException, InterruptedException {
        // The log file first, so that it records everything that follows.
        JSeshLogging.configure();
        // Apply the user-chosen locale before anything loads resource bundles.
        ApplicationUIPreferences.applyStoredLocale();
        // Same for the interface scale, before any Swing component exists.
        ApplicationUIPreferences.applyStoredUiScale();
        // And for the theme of the window title bars (macOS).
        ApplicationUIPreferences.applyStoredTheme();
        JSeshStartup startup = new JSeshStartup();
        startup.main(args);
        // Writes to the log what the user interface does when it freezes.
        // Started last, as it starts AWT.
        EventDispatchWatchdog.start();
    }

}
