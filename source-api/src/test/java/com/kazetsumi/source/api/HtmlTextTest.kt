package com.kazetsumi.source.api

import org.junit.Assert.assertEquals
import org.junit.Test

class HtmlTextTest {
    @Test
    fun decodesNamedAndNumericEntities() {
        assertEquals("A – B & \"C\" 'D' ★", HtmlText.unescape("A &#8211; B &amp; &quot;C&quot; &#39;D&#39; &#x2605;"))
    }

    @Test
    fun keepsParagraphsAsLines() {
        assertEquals("First line\nSecond & last", HtmlText.toText("<p>First <b>line</b></p>\n<p>Second &amp; last</p>"))
    }
}
