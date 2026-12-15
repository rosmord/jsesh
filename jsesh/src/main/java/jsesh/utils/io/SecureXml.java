/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.utils.io;

import java.io.StringReader;

import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

/// XML readers for untrusted data (SVG files stored in documents, for
/// instance).
///
/// The readers are hardened against XXE (XML external entities):
///
/// - secure processing is on, which bounds entity expansion (the "billion
///   laughs" attack);
/// - external general and parameter entities and external DTDs are not
///   loaded, and the entity resolver returns an empty source, so no file or
///   URL named in the data is ever opened;
/// - XInclude is off.
///
/// A `DOCTYPE` is still accepted (old Illustrator files have one), but
/// nothing external is fetched.
public final class SecureXml {

    private SecureXml() {
    }

    /// A namespace-aware SAX reader for untrusted XML. Set its content and
    /// error handlers before parsing.
    ///
    /// @return a new reader.
    /// @throws SAXException if the parser can't be configured.
    public static XMLReader newXmlReader() throws SAXException {
        try {
            SAXParserFactory parserFactory = SAXParserFactory.newInstance();
            parserFactory.setValidating(false);
            parserFactory.setFeature("http://xml.org/sax/features/namespaces", true);
            parserFactory.setFeature("http://xml.org/sax/features/namespace-prefixes", false);
            parserFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            parserFactory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            parserFactory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            parserFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            parserFactory.setXIncludeAware(false);
            XMLReader reader = parserFactory.newSAXParser().getXMLReader();
            reader.setEntityResolver((publicId, systemId) -> new InputSource(new StringReader("")));
            return reader;
        } catch (ParserConfigurationException e) {
            throw new SAXException(e);
        }
    }
}
