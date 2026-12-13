# Adaptation of the Application Framework for JHotdraw 

This is a fork from [Werner Randelshofer's version of JHotdraw](https://www.randelshofer.ch/oop/jhotdraw/index.html).

I use JHotdraw as a generic application framework (not as a drawing app), as Werner Randelshofer has written a sound basis for document-oriented softwares.

To ease maintenance of this JSesh-specific port, I have removed the main part of JHotdraw (a basis for graph-based applications), and kept mainly the application framework part.

A simplification is that I need only a version which is close to Macintosh applications: one MDI in different windows.

On Linux and Windows, the app will often lauch one instance of itself for each file it opens when double clicking files.

All bugs are mine, and the merit of the organisation is Werner Randelshofer's. You might want to see the original code instead of this one.

You can license JHotDraw 7 either using an LGPL license or using a Creative Commons Attribution (by) 2.5 license.

I use the LGPL here.
