/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 * 
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 *
 * Created on 7 juil. 2005 by rosmord
 */
package jsesh.utils.swing;

import java.text.ParseException;
import java.util.HashSet;

import javax.swing.text.DefaultFormatter;

/**
 * @author rosmord
 *
 * A formatter to use with JFormattedTextFields, which prevents some chars to be entered.
 */
public class RestrictedCharFormatter extends DefaultFormatter {

    // The set of forbidden chars (entered as unicode codepoints).
    HashSet<Integer> codePoints;
    
    /**
     * 
     */
    public RestrictedCharFormatter() {       
        codePoints= new HashSet<>();
        setAllowsInvalid(false);
    }
    
    public RestrictedCharFormatter(int [] chars) {
        this();
        for(int i=0; i< chars.length; i++) {
            codePoints.add(chars[i]);
        }
    }
    
    /* (non-Javadoc)
     * @see javax.swing.JFormattedTextField.AbstractFormatter#stringToValue(java.lang.String)
     */
    public Object stringToValue(String text) throws ParseException {
        //StringBuffer buffer= new StringBuffer();        
        // TODO : THIS METHOD MUST BE UPDATED WHEN FULL JDK 1.5 IS USED,
        // TO TAKE ADVANTAGE AT THE FULL UNICODE SYSTEM.
        for (int i=0; i< text.length(); i++) {
            if (codePoints.contains((int) text.charAt(i))) {
                throw new ParseException("error ",i);
            }
        }
        
        return text;
    }

    /* (non-Javadoc)
     * @see javax.swing.JFormattedTextField.AbstractFormatter#valueToString(java.lang.Object)
     */
    public String valueToString(Object value) throws ParseException {
        String result= null;
        if (value instanceof String)
            result= (String) value;        
        return result;
    }

}
