package com.grimoire.app.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import kotlin.math.max

/** Draws the old page over Readium's live destination page while a curl is in flight. */
internal class PageCurlOverlayView(context: Context) : View(context) {
    private var page: Bitmap? = null
    var progress: Float = 0f
        private set
    private var originX = 0f
    // The visible sheet is attached to the top edge and curls toward the pointer.
    // Keep the actual gesture origin separately so cancel/settle travel stays exact.
    private var curlAnchorX = 0f
    private var fingerX = 0f
    private var fingerY = 0f
    private var dragSign = -1f
    private var paperColor = Color.rgb(246, 241, 231)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val frontPath = Path()
    private val backPath = Path()
    private val emptyPageShader = LinearGradient(0f, 0f, 1f, 0f, Color.TRANSPARENT, Color.TRANSPARENT, Shader.TileMode.CLAMP)
    // Compile before the first gesture so shader setup is not on the drag path.
    private var runtimeShader: RuntimeShader? = if (Build.VERSION.SDK_INT >= 33) RuntimeShader(CURL_SHADER) else null

    fun begin(bitmap: Bitmap, touchX: Float, currentX: Float, currentY: Float) {
        page = bitmap
        originX = touchX
        curlAnchorX = touchX
        fingerX = currentX
        val travelX = currentX - touchX
        dragSign = if (travelX < 0f) -1f else 1f
        fingerY = currentY
        progress = (kotlin.math.abs(travelX) / width.coerceAtLeast(1)).coerceIn(0f, 1f)
        if (bitmap.width > 2 && bitmap.height > 2) paperColor = bitmap.getPixel(1, 1)
        if (Build.VERSION.SDK_INT >= 33) {
            val input = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            input.setLocalMatrix(Matrix().apply {
                setScale(width.coerceAtLeast(1).toFloat() / bitmap.width, height.coerceAtLeast(1).toFloat() / bitmap.height)
            })
            runtimeShader?.setInputShader("page", input)
        }
        visibility = VISIBLE
        invalidate()
    }

    fun setDragPosition(x: Float, y: Float) {
        // A reverse drag can unwind the sheet, but must not start a curl
        // in the opposite direction within the same page-turn transaction.
        fingerX = if (dragSign < 0f) x.coerceAtMost(originX) else x.coerceAtLeast(originX)
        fingerY = y.coerceIn(0f, height.toFloat().coerceAtLeast(1f))
        progress = (kotlin.math.abs(fingerX - originX) / width.coerceAtLeast(1)).coerceIn(0f, 1f)
        invalidate()
    }

    fun setProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
        val distance = progress * width
        fingerX = originX + dragSign * distance
        invalidate()
    }

    fun finish() {
        page = null
        // RuntimeShader keeps its input shader, which keeps the snapshot.
        // Replace that input without recompiling the shader for the next turn.
        if (Build.VERSION.SDK_INT >= 33) runtimeShader?.setInputShader("page", emptyPageShader)
        // The previous frame may still reference the bitmap in a hardware
        // display list. Let the view system release it after that frame.
        visibility = INVISIBLE
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bitmap = page ?: return
        if (width <= 0 || height <= 0) return
        if (progress < 0.025f) {
            canvas.drawBitmap(bitmap, null, android.graphics.Rect(0, 0, width, height), paint)
            return
        }
        // Keep the overlay transparent outside the lifted sheet so Readium's
        // live destination page can show through as the old page turns away.
        if (Build.VERSION.SDK_INT >= 33) drawShaderCurl(canvas, bitmap) else drawCanvasCurl(canvas, bitmap)
    }

    @RequiresApi(33)
    private fun drawShaderCurl(canvas: Canvas, bitmap: Bitmap) {
        val shader = runtimeShader ?: return
        shader.setFloatUniform("size", width.toFloat(), height.toFloat())
        shader.setFloatUniform("progress", progress)
        shader.setFloatUniform("origin", curlAnchorX, 0f)
        shader.setFloatUniform("finger", fingerX, fingerY)
        shader.setFloatUniform("turnDirection", dragSign)
        paint.shader = shader
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
    }

    private fun drawCanvasCurl(canvas: Canvas, bitmap: Bitmap) {
        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()
        val sx = width.toFloat() / bitmap.width
        val sy = height.toFloat() / bitmap.height
        val bend = width * (0.015f + progress * 0.08f)
        val fold = fingerX
        val curlWidth = max(1f, width * (0.035f + progress * 0.18f))
        val direction = -dragSign
        fun edgeY(y: Float): Float = fold + direction * kotlin.math.sin(((y - fingerY) / height) * Math.PI).toFloat() * bend
        fun addSide(baseX: Float, y: Float): Float = baseX + direction * curlWidth * (0.5f + 0.5f * kotlin.math.sin((y / height) * Math.PI).toFloat())

        canvas.save()
        frontPath.reset()
        if (dragSign < 0f) {
            frontPath.moveTo(0f, 0f)
            frontPath.lineTo(edgeY(0f), 0f)
            frontPath.quadTo(edgeY(viewHeight * 0.5f), viewHeight * 0.5f, edgeY(viewHeight), viewHeight)
            frontPath.lineTo(0f, viewHeight)
        } else {
            frontPath.moveTo(width.toFloat(), 0f)
            frontPath.lineTo(edgeY(0f), 0f)
            frontPath.quadTo(edgeY(viewHeight * 0.5f), viewHeight * 0.5f, edgeY(viewHeight), viewHeight)
            frontPath.lineTo(viewWidth, viewHeight)
        }
        frontPath.close()
        canvas.clipPath(frontPath)
        canvas.scale(sx, sy)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        canvas.restore()

        backPath.reset()
        val top = edgeY(0f)
        val middle = edgeY(viewHeight * 0.5f)
        val bottom = edgeY(viewHeight)
        val topOuter = addSide(top, 0f)
        val midOuter = addSide(middle, viewHeight * 0.5f)
        val bottomOuter = addSide(bottom, viewHeight)
        if (dragSign < 0f) {
            backPath.moveTo(top, 0f)
            backPath.quadTo(middle, viewHeight * 0.5f, bottom, viewHeight)
            backPath.lineTo(bottomOuter, viewHeight)
            backPath.quadTo(midOuter, viewHeight * 0.5f, topOuter, 0f)
        } else {
            backPath.moveTo(top, 0f)
            backPath.quadTo(middle, viewHeight * 0.5f, bottom, viewHeight)
            backPath.lineTo(bottomOuter, viewHeight)
            backPath.quadTo(midOuter, viewHeight * 0.5f, topOuter, 0f)
        }
        backPath.close()
        paint.color = paperColor
        paint.shader = LinearGradient(
            if (dragSign < 0f) top else topOuter, 0f,
            if (dragSign < 0f) topOuter else top, 0f,
            intArrayOf(Color.argb(90, 0, 0, 0), paperColor, Color.argb(125, 0, 0, 0)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(backPath, paint)
        paint.shader = null
        paint.color = Color.WHITE
    }

    private companion object {
        private const val CURL_SHADER = """
            uniform shader page;
            uniform float2 size;
            uniform float progress;
            uniform float2 origin;
            uniform float2 finger;
            uniform float turnDirection;
            half4 main(float2 point) {
                float p = clamp(progress, 0.0, 1.0);
                if (p < 0.025) return page.eval(point);
                float direction = turnDirection;
                // The fold bows gently around the pointer. Pixels on the visible
                // face are mapped onto a quarter cylinder, compressing the page
                // toward its edge instead of mirroring its text across a strip.
                float y = clamp(point.y / max(size.y, 1.0), 0.0, 1.0);
                float bend = size.x * (0.018 + 0.035 * p);
                float edgeX = finger.x + direction * sin((y - finger.y / max(size.y, 1.0)) * 3.14159265) * bend;
                float side = -direction * (point.x - edgeX);
                if (side <= 0.0) return page.eval(point);

                float curlWidth = size.x * (0.28 + p * 0.12) * (0.90 + 0.10 * sin(y * 3.14159265));
                if (side >= curlWidth) {
                    float shadow = 0.20 * exp(-(side - curlWidth) / max(size.x * 0.028, 1.0));
                    return half4(0.0, 0.0, 0.0, shadow);
                }
                float t = clamp(side / curlWidth, 0.0, 1.0);
                // Keep the curl just shy of edge-on so text doesn't collapse
                // into a harsh seam while the page is being dragged slowly.
                float angle = asin(t * 0.90);
                float radius = curlWidth;
                float arcDistance = radius * angle;
                float sourceX = edgeX - direction * arcDistance;
                float2 sourcePoint = clamp(float2(sourceX, point.y), float2(0.0), size);
                half4 front = page.eval(sourcePoint);
                float facing = sqrt(max(0.0, 1.0 - t * t * 0.81));
                float crease = exp(-abs(t - 0.10) * 15.0);
                float highlight = exp(-abs(t - 0.78) * 16.0);
                float shade = 0.72 + 0.24 * facing - 0.10 * crease + 0.10 * highlight;
                return half4(front.rgb * shade, front.a);
            }
        """
    }
}
