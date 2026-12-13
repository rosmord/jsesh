# JSesh CSV Annotation Export

To use effectively the JSesh unique id feature, we are considering adding an export format to JSesh tailored for NLP or other processing.

The format would use CSV, and look like:

SignId, SignCode, GardinerCode, unicode, endingCode, grammaticalCode

- SignCode would be the sign of the code **as it is typed in the text**
- unicode would be the Unicode character of the sign, if available (empty otherwise). Only exact equivalences are used: approximate ones (e.g. `A1B`, close to `A1`) are not exported.
- optionaly, other sign modifiers might be exported.

This would allow one to use those documents to produce output such as:

L1\sid1:D21\sid2-M17\sid3-A40\sid4-L1\sid5-%insert[dir=b](I10\sid6,O34\sid7)-I9\sid8

~~~text
SignId, SignCode, GardinerCode, unicode, endingCode, grammaticalCode
1,xpr,L1,𓆣,,
2,r,D21,𓂋,,
3,i,M17,𓇋,,
4,A40,A40,𓀭,word,
5,xpr,L1,𓆣,word,
6,D,I10,𓆓,,
7,z,O34,𓊃,,
8,f,I9,𓆑,sentence,
~~~

Word and sentence endings are given in the `endingCode` column: empty, `word` or `sentence`. A sentence ending is also a word ending, so a non-empty cell marks the end of a word.

Then, one would be able to add other columns:

~~~text
SignId, SignCode, GardinerCode, unicode, endingCode, grammaticalCode,type,value
1,xpr,L1,𓆣,,,phon,xpr
2,r,D21,𓂋,,,interp,r
3,i,M17,𓇋,,,phon,i
4,A40,A40,𓀭,word,,det,GOD
5,xpr,L1,𓆣,word,,phon,xpr
6,D,I10,𓆓,,,phon,D
7,z,O34,𓊃,,,phon,s
8,f,I9,𓆑,sentence,,phon,f
~~~

The first column, with the **SID** would allow to link with the original file or with an SVG output.

