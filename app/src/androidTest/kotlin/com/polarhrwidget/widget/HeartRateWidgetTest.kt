package com.polarhrwidget.widget

import android.content.Context
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.polarhrwidget.R
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeartRateWidgetTest {
    @Test
    fun threeDigitReadingFitsInOneLockStarCell() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val density = context.resources.displayMetrics.density
        fun exact(dp: Int) = MeasureSpec.makeMeasureSpec((dp * density).roundToInt(), MeasureSpec.EXACTLY)

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val views = RemoteViews(context.packageName, R.layout.widget_heart_rate)
            views.setTextViewText(R.id.tv_bpm, "188")
            val widget = views.apply(context, FrameLayout(context))
            widget.measure(exact(99), exact(108))
            widget.layout(0, 0, widget.measuredWidth, widget.measuredHeight)

            val number = widget.findViewById<TextView>(R.id.tv_bpm)
            assertEquals(1, number.lineCount)
            assertTrue(number.layout.getLineWidth(0) <= number.width)
            assertTrue(number.layout.height <= number.height)
        }
    }
}
