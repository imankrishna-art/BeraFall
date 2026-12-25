package dev.ankanbera.berafall.accessibility

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import dev.ankanbera.berafall.core.model.ScreenBounds
import dev.ankanbera.berafall.core.model.ScreenElement

/**
 * Flattens AccessibilityNodeInfo into numbered ScreenElements.
 * Strictly omits text inside password fields (isPassword == true).
 */
object ScreenTreeSerializer {

    fun collectElements(
        root: AccessibilityNodeInfo?,
        maxElements: Int = 180
    ): List<ScreenElement> {
        if (root == null) return emptyList()
        val result = mutableListOf<ScreenElement>()
        val rect = Rect()

        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null || result.size >= maxElements) return
            node.getBoundsInScreen(rect)
            val isPassword = node.isPassword
            val text = if (isPassword) "" else node.text?.toString().orEmpty().trim()
            val desc = if (isPassword) "" else node.contentDescription?.toString().orEmpty().trim()

            if ((node.isClickable || node.isEditable || text.isNotEmpty() || desc.isNotEmpty()) && !rect.isEmpty) {
                result += ScreenElement(
                    index = result.size + 1,
                    className = node.className?.toString().orEmpty(),
                    text = text,
                    contentDescription = desc,
                    viewId = node.viewIdResourceName,
                    clickable = node.isClickable,
                    editable = node.isEditable,
                    isPassword = isPassword,
                    bounds = ScreenBounds(rect.left, rect.top, rect.right, rect.bottom)
                )
            }

            for (i in 0 until node.childCount) {
                walk(node.getChild(i))
            }
        }

        walk(root)
        return result
    }
}
