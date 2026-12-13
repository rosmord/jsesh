/* @(#)package-info.java
 *
 * Copyright (c) 1996-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 *
 * You may not use, copy or modify this file, except in compliance with the
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 *
 * @author Werner Randelshofer
 * @version $Id: package-info.java 723 2010-12-28 14:31:24Z rawcoder $
*/

/**
Defines a framework for document oriented applications and provides default
implementations.
<p>
Supports single document interface (SDI), multiple document interface (MDI),
the Mac OS X application document interface (OSX), and applets.
</p>
<p>
    Key interfaces in this framework: {@link jhd.applicationframework.app.Application},
     {@link jhd.applicationframework.app.ApplicationModel}, {@link jhd.applicationframework.app.View}.
</p>
*/
@DefaultAnnotation(NonNull.class)
package jhd.applicationframework.app;

import jhd.applicationframework.app.osx.NonNull;
import jhd.applicationframework.app.osx.DefaultAnnotation;

