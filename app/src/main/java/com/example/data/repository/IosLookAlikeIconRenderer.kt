package com.example.data.repository

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates original, trademark-free, iPhone-inspired look-alike artwork
 * for common core Android app categories (Browser, Phone, Messages, Camera,
 * Settings, Photos, Clock, Calendar, Mail, Maps, Notes, Calculator, Music,
 * Weather, Files, App Store, Wallet, Contacts, Video).
 *
 * Returns null for unmatched 3rd-party apps so their real app icon is used.
 */
object IosLookAlikeIconRenderer {

    enum class CoreIconKind(val displayName: String) {
        BROWSER("Compass"),
        PHONE("Phone"),
        CONTACTS("Contacts"),
        MESSAGES("Messages"),
        CAMERA("Camera"),
        PHOTOS("Photos"),
        SETTINGS("Gears"),
        CLOCK("Clock"),
        CALENDAR("Calendar"),
        MAIL("Mail"),
        MAPS("Maps"),
        NOTES("Notes"),
        CALCULATOR("Calculator"),
        MUSIC("Music"),
        WEATHER("Weather"),
        FILES("Files"),
        STORE("Store"),
        WALLET("Wallet"),
        VIDEO("Video")
    }

    fun tryRenderThemedIcon(
        packageName: String,
        label: String,
        size: Int,
        translucentAlpha: Int = 255,
        clearMode: Boolean = false
    ): Bitmap? {
        val kind = matchKind(packageName.lowercase(), label.lowercase()) ?: return null
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawKind(canvas, kind, size.toFloat(), translucentAlpha, clearMode)
        return bmp
    }

    fun renderPresetIcon(
        kind: CoreIconKind,
        size: Int,
        translucentAlpha: Int = 255,
        clearMode: Boolean = false
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawKind(canvas, kind, size.toFloat(), translucentAlpha, clearMode)
        return bmp
    }

    private fun matchKind(pkg: String, lbl: String): CoreIconKind? {
        return when {
            pkg.contains("chrome") || pkg.contains("browser") || pkg.contains("firefox") ||
                pkg.contains("opera") || pkg.contains("brave") || pkg.contains("duckduckgo") ||
                pkg.contains("sbrowser") || pkg.contains("vivaldi") || pkg.contains("emmx") ||
                lbl == "browser" || lbl == "chrome" || lbl == "internet" || lbl == "peramban" -> CoreIconKind.BROWSER

            pkg.contains("dialer") || pkg.contains("telecom") || pkg.contains("incallui") ||
                (pkg.contains("phone") && !pkg.contains("headphones")) ||
                lbl == "phone" || lbl == "telepon" -> CoreIconKind.PHONE

            pkg.contains("contacts") || lbl == "contacts" || lbl == "kontak" -> CoreIconKind.CONTACTS

            pkg.contains("messaging") || pkg.contains("android.apps.messaging") ||
                pkg.contains("mms") || pkg.contains("sms") ||
                lbl == "messages" || lbl == "pesan" -> CoreIconKind.MESSAGES

            pkg.contains("camera") || lbl == "camera" || lbl == "kamera" -> CoreIconKind.CAMERA

            pkg.contains("photos") || pkg.contains("gallery") || pkg.contains("album") ||
                lbl == "photos" || lbl == "gallery" || lbl == "galeri" -> CoreIconKind.PHOTOS

            pkg == "com.android.settings" || pkg.endsWith(".settings") ||
                lbl == "settings" || lbl == "pengaturan" || lbl == "setelan" -> CoreIconKind.SETTINGS

            pkg.contains("deskclock") || pkg.endsWith(".clock") ||
                lbl == "clock" || lbl == "jam" -> CoreIconKind.CLOCK

            pkg.contains("calendar") || lbl == "calendar" || lbl == "kalender" -> CoreIconKind.CALENDAR

            pkg.contains("gm") && pkg.contains("google") || pkg.contains("email") ||
                pkg.contains("outlook") || pkg.contains("k9") || pkg.contains("spark") ||
                lbl == "gmail" || lbl == "mail" || lbl == "email" -> CoreIconKind.MAIL

            pkg.contains("apps.maps") || pkg.contains("waze") ||
                lbl == "maps" || lbl == "peta" -> CoreIconKind.MAPS

            pkg.contains("keep") || pkg.contains("notes") || pkg.contains("memo") ||
                lbl == "notes" || lbl == "catatan" -> CoreIconKind.NOTES

            pkg.contains("calculator") || lbl == "calculator" || lbl == "kalkulator" -> CoreIconKind.CALCULATOR

            pkg.contains("music") || pkg.contains("spotify") || pkg.contains("apple.android.music") ||
                lbl == "music" || lbl == "musik" -> CoreIconKind.MUSIC

            pkg.contains("weather") || lbl == "weather" || lbl == "cuaca" -> CoreIconKind.WEATHER

            pkg.contains("documentsui") || pkg.contains("filemanager") || pkg.endsWith(".files") ||
                pkg.contains("nb.files") || lbl == "files" || lbl == "berkas" || lbl == "file" -> CoreIconKind.FILES

            pkg.contains("vending") || pkg.contains("fdroid") || pkg.contains("aurora.store") ||
                lbl == "play store" || lbl == "store" || lbl == "app store" -> CoreIconKind.STORE

            pkg.contains("wallet") || pkg.contains("google.android.apps.nbu") ||
                lbl == "wallet" || lbl == "dompet" -> CoreIconKind.WALLET

            pkg.contains("youtube") && !pkg.contains("music") ||
                lbl == "youtube" || lbl == "videos" -> CoreIconKind.VIDEO

            else -> null
        }
    }

    private fun drawKind(
        canvas: Canvas,
        kind: CoreIconKind,
        s: Float,
        bgAlpha: Int,
        clearMode: Boolean
    ) {
        val alpha = if (clearMode) 64 else bgAlpha
        when (kind) {
            CoreIconKind.BROWSER -> drawCompassBrowser(canvas, s, alpha, clearMode)
            CoreIconKind.PHONE -> drawPhone(canvas, s, alpha, clearMode)
            CoreIconKind.CONTACTS -> drawContacts(canvas, s, alpha, clearMode)
            CoreIconKind.MESSAGES -> drawMessages(canvas, s, alpha, clearMode)
            CoreIconKind.CAMERA -> drawCamera(canvas, s, alpha, clearMode)
            CoreIconKind.PHOTOS -> drawPhotos(canvas, s, alpha, clearMode)
            CoreIconKind.SETTINGS -> drawSettings(canvas, s, alpha, clearMode)
            CoreIconKind.CLOCK -> drawClock(canvas, s, alpha, clearMode)
            CoreIconKind.CALENDAR -> drawCalendar(canvas, s, alpha, clearMode)
            CoreIconKind.MAIL -> drawMail(canvas, s, alpha, clearMode)
            CoreIconKind.MAPS -> drawMaps(canvas, s, alpha, clearMode)
            CoreIconKind.NOTES -> drawNotes(canvas, s, alpha, clearMode)
            CoreIconKind.CALCULATOR -> drawCalculator(canvas, s, alpha, clearMode)
            CoreIconKind.MUSIC -> drawMusic(canvas, s, alpha, clearMode)
            CoreIconKind.WEATHER -> drawWeather(canvas, s, alpha, clearMode)
            CoreIconKind.FILES -> drawFiles(canvas, s, alpha, clearMode)
            CoreIconKind.STORE -> drawStore(canvas, s, alpha, clearMode)
            CoreIconKind.WALLET -> drawWallet(canvas, s, alpha, clearMode)
            CoreIconKind.VIDEO -> drawVideo(canvas, s, alpha, clearMode)
        }
    }

    private fun fillLinearBg(canvas: Canvas, s: Float, topColor: Int, bottomColor: Int, alpha: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, s,
                withAlpha(topColor, alpha),
                withAlpha(bottomColor, alpha),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, s, s, p)
    }

    private fun drawCompassBrowser(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        if (clear) {
            fillLinearBg(canvas, s, Color.WHITE, Color.WHITE, alpha)
        } else {
            // Crisp white outer border ring + radiant sky-to-royal dial
            fillLinearBg(canvas, s, Color.rgb(248, 250, 255), Color.rgb(232, 238, 248), alpha)
            val dialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    s * 0.5f, s * 0.35f, s * 0.45f,
                    withAlpha(Color.rgb(34, 198, 255), (alpha * 0.98f).toInt().coerceAtMost(255)),
                    withAlpha(Color.rgb(12, 98, 235), (alpha * 0.98f).toInt().coerceAtMost(255)),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.40f, dialPaint)
        }

        // Compass tick marks around dial
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 255, 255)
            strokeWidth = s * 0.014f
            strokeCap = Paint.Cap.ROUND
        }
        val cx = s * 0.5f
        val cy = s * 0.5f
        for (i in 0 until 24) {
            val deg = i * 15.0
            val rad = Math.toRadians(deg)
            val rOuter = s * 0.36f
            val rInner = if (i % 2 == 0) s * 0.30f else s * 0.33f
            canvas.drawLine(
                cx + (cos(rad) * rInner).toFloat(),
                cy + (sin(rad) * rInner).toFloat(),
                cx + (cos(rad) * rOuter).toFloat(),
                cy + (sin(rad) * rOuter).toFloat(),
                tickPaint
            )
        }

        // Tilted 45-degree diamond compass needle
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(42f)
        val redNeedle = Path().apply {
            moveTo(0f, -s * 0.28f)
            lineTo(s * 0.068f, 0f)
            lineTo(-s * 0.068f, 0f)
            close()
        }
        val whiteNeedle = Path().apply {
            moveTo(0f, s * 0.28f)
            lineTo(s * 0.068f, 0f)
            lineTo(-s * 0.068f, 0f)
            close()
        }
        canvas.drawPath(
            redNeedle,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (clear) Color.argb(235, 255, 255, 255) else Color.rgb(255, 62, 54)
            }
        )
        canvas.drawPath(
            whiteNeedle,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(245, 245, 248, 255)
            }
        )
        canvas.drawCircle(0f, 0f, s * 0.025f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 225, 235) })
        canvas.restore()
    }

    private fun drawPhone(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(92, 232, 118), Color.rgb(34, 184, 68), alpha)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        canvas.save()
        canvas.translate(s * 0.5f, s * 0.5f)
        canvas.rotate(-42f)
        val arcRect = RectF(-s * 0.28f, -s * 0.14f, s * 0.28f, s * 0.28f)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = s * 0.125f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(arcRect, 200f, 140f, false, stroke)
        // Earpiece & mouthpiece caps
        canvas.drawRoundRect(RectF(-s * 0.32f, -s * 0.03f, -s * 0.16f, s * 0.14f), s * 0.05f, s * 0.05f, paint)
        canvas.drawRoundRect(RectF(s * 0.16f, -s * 0.03f, s * 0.32f, s * 0.14f), s * 0.05f, s * 0.05f, paint)
        canvas.restore()
    }

    private fun drawMessages(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(96, 238, 122), Color.rgb(36, 190, 70), alpha)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val bubble = RectF(s * 0.17f, s * 0.21f, s * 0.83f, s * 0.72f)
        canvas.drawOval(bubble, paint)
        val tail = Path().apply {
            moveTo(s * 0.30f, s * 0.65f)
            lineTo(s * 0.21f, s * 0.81f)
            lineTo(s * 0.44f, s * 0.69f)
            close()
        }
        canvas.drawPath(tail, paint)
    }

    private fun drawCamera(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(225, 229, 236), Color.rgb(138, 144, 155), alpha)
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.argb(220, 255, 255, 255) else Color.rgb(32, 34, 40)
        }
        // Camera top bump
        val bump = Path().apply {
            moveTo(s * 0.34f, s * 0.30f)
            lineTo(s * 0.40f, s * 0.23f)
            lineTo(s * 0.60f, s * 0.23f)
            lineTo(s * 0.66f, s * 0.30f)
            close()
        }
        canvas.drawPath(bump, bodyPaint)
        canvas.drawRoundRect(RectF(s * 0.16f, s * 0.29f, s * 0.84f, s * 0.76f), s * 0.08f, s * 0.08f, bodyPaint)

        // Lens ring
        canvas.drawCircle(s * 0.5f, s * 0.53f, s * 0.165f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.argb(180, 60, 70, 90) else Color.rgb(88, 94, 108)
        })
        canvas.drawCircle(s * 0.5f, s * 0.53f, s * 0.115f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                s * 0.46f, s * 0.49f, s * 0.12f,
                Color.rgb(66, 135, 245), Color.rgb(16, 26, 48), Shader.TileMode.CLAMP
            )
        })
        canvas.drawCircle(s * 0.46f, s * 0.49f, s * 0.032f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 255, 255, 255)
        })
        // Flash dot
        canvas.drawCircle(s * 0.73f, s * 0.38f, s * 0.028f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 204, 64)
        })
    }

    private fun drawPhotos(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(252, 253, 255), Color.rgb(238, 242, 248), alpha)
        val colors = listOf(
            Color.rgb(255, 149, 0),
            Color.rgb(255, 204, 0),
            Color.rgb(76, 217, 100),
            Color.rgb(90, 200, 250),
            Color.rgb(0, 122, 255),
            Color.rgb(88, 86, 214),
            Color.rgb(255, 45, 85),
            Color.rgb(255, 59, 48)
        )
        val cx = s * 0.5f
        val cy = s * 0.5f
        for (i in colors.indices) {
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(i * 45f)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (clear) Color.argb(175, 255, 255, 255) else withAlpha(colors[i], 215)
            }
            canvas.drawRoundRect(
                RectF(-s * 0.09f, -s * 0.36f, s * 0.09f, -s * 0.06f),
                s * 0.09f, s * 0.09f, p
            )
            canvas.restore()
        }
    }

    private fun drawSettings(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(184, 190, 200), Color.rgb(112, 118, 128), alpha)
        val cx = s * 0.5f
        val cy = s * 0.5f
        canvas.drawCircle(cx, cy, s * 0.34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 38, 42, 50)
        })
        val gearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 232, 236, 242)
        }
        // Teeth
        for (i in 0 until 10) {
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(i * 36f)
            canvas.drawRoundRect(
                RectF(-s * 0.045f, -s * 0.33f, s * 0.045f, -s * 0.21f),
                s * 0.015f, s * 0.015f, gearPaint
            )
            canvas.restore()
        }
        canvas.drawCircle(cx, cy, s * 0.24f, gearPaint)
        canvas.drawCircle(cx, cy, s * 0.13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(66, 72, 82)
        })
        canvas.drawCircle(cx, cy, s * 0.06f, gearPaint)
    }

    private fun drawClock(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(34, 36, 42), Color.rgb(18, 19, 24), alpha)
        val cx = s * 0.5f
        val cy = s * 0.5f
        canvas.drawCircle(cx, cy, s * 0.38f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.argb(210, 255, 255, 255) else Color.WHITE
        })
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(36, 38, 44)
            strokeWidth = s * 0.018f
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 12) {
            val rad = Math.toRadians(i * 30.0)
            canvas.drawLine(
                cx + (cos(rad) * s * 0.29f).toFloat(),
                cy + (sin(rad) * s * 0.29f).toFloat(),
                cx + (cos(rad) * s * 0.34f).toFloat(),
                cy + (sin(rad) * s * 0.34f).toFloat(),
                tickPaint
            )
        }
        // Hour & minute hands
        val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 24, 28)
            strokeWidth = s * 0.032f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, cy, cx - s * 0.14f, cy - s * 0.11f, handPaint)
        canvas.drawLine(cx, cy, cx + s * 0.19f, cy - s * 0.17f, handPaint)
        // Orange second hand
        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 149, 0)
            strokeWidth = s * 0.016f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, cy + s * 0.06f, cx, cy - s * 0.27f, secPaint)
        canvas.drawCircle(cx, cy, s * 0.032f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 149, 0) })
    }

    private fun drawCalendar(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(255, 255, 255), Color.rgb(242, 244, 248), alpha)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.argb(140, 255, 255, 255) else withAlpha(Color.rgb(255, 59, 48), (alpha * 0.98f).toInt().coerceAtMost(255))
        }
        canvas.drawRect(0f, 0f, s, s * 0.31f, headerPaint)
        val dayText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = s * 0.13f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("THU", s * 0.5f, s * 0.22f, dayText)
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.WHITE else Color.rgb(28, 28, 32)
            textSize = s * 0.48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("17", s * 0.5f, s * 0.77f, numPaint)
    }

    private fun drawMail(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(66, 186, 255), Color.rgb(16, 108, 238), alpha)
        val env = RectF(s * 0.17f, s * 0.28f, s * 0.83f, s * 0.72f)
        canvas.drawRoundRect(env, s * 0.05f, s * 0.05f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        val fold = Path().apply {
            moveTo(s * 0.19f, s * 0.30f)
            lineTo(s * 0.50f, s * 0.54f)
            lineTo(s * 0.81f, s * 0.30f)
        }
        canvas.drawPath(fold, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.rgb(180, 210, 240) else Color.rgb(22, 122, 242)
            style = Paint.Style.STROKE
            strokeWidth = s * 0.032f
            strokeJoin = Paint.Join.ROUND
        })
    }

    private fun drawMaps(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(245, 241, 224), Color.rgb(228, 235, 218), alpha)
        if (!clear) {
            // Park green block & highway
            canvas.drawRect(0f, 0f, s * 0.45f, s * 0.45f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(Color.rgb(142, 218, 134), alpha)
            })
            canvas.drawRect(s * 0.55f, s * 0.55f, s, s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(Color.rgb(138, 206, 250), alpha)
            })
            val road = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(Color.rgb(255, 212, 102), alpha)
                strokeWidth = s * 0.11f
            }
            canvas.drawLine(0f, s * 0.68f, s, s * 0.25f, road)
            canvas.drawLine(s * 0.35f, 0f, s * 0.65f, s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(Color.WHITE, alpha)
                strokeWidth = s * 0.09f
            })
        }
        // Navigation circular badge
        canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 128, 255)
        })
        val arrow = Path().apply {
            moveTo(s * 0.5f, s * 0.37f)
            lineTo(s * 0.60f, s * 0.60f)
            lineTo(s * 0.5f, s * 0.54f)
            lineTo(s * 0.40f, s * 0.60f)
            close()
        }
        canvas.drawPath(arrow, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
    }

    private fun drawNotes(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(255, 253, 245), Color.rgb(245, 242, 230), alpha)
        canvas.drawRect(0f, 0f, s, s * 0.28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.argb(135, 255, 255, 255) else withAlpha(Color.rgb(255, 204, 0), alpha)
        })
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.argb(160, 255, 255, 255) else Color.argb(120, 170, 172, 180)
            strokeWidth = s * 0.018f
        }
        for (i in 0..3) {
            val y = s * (0.43f + i * 0.14f)
            canvas.drawLine(s * 0.15f, y, s * 0.85f, y, linePaint)
        }
    }

    private fun drawCalculator(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(38, 40, 46), Color.rgb(20, 21, 26), alpha)
        canvas.drawRoundRect(
            RectF(s * 0.16f, s * 0.15f, s * 0.84f, s * 0.34f),
            s * 0.05f, s * 0.05f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(66, 70, 80) }
        )
        val r = s * 0.075f
        val xs = listOf(s * 0.28f, s * 0.50f, s * 0.72f)
        val ys = listOf(s * 0.50f, s * 0.72f)
        for (yi in ys.indices) {
            for (xi in xs.indices) {
                val color = if (xi == 2) {
                    if (clear) Color.WHITE else Color.rgb(255, 159, 10)
                } else {
                    Color.rgb(112, 116, 126)
                }
                canvas.drawCircle(xs[xi], ys[yi], r, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
            }
        }
    }

    private fun drawMusic(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(255, 92, 120), Color.rgb(245, 32, 62), alpha)
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(s * 0.35f, s * 0.67f, s * 0.095f, notePaint)
        canvas.drawCircle(s * 0.65f, s * 0.61f, s * 0.095f, notePaint)
        canvas.drawRect(s * 0.40f, s * 0.28f, s * 0.45f, s * 0.67f, notePaint)
        canvas.drawRect(s * 0.70f, s * 0.23f, s * 0.75f, s * 0.61f, notePaint)
        val beam = Path().apply {
            moveTo(s * 0.40f, s * 0.28f)
            lineTo(s * 0.75f, s * 0.21f)
            lineTo(s * 0.75f, s * 0.32f)
            lineTo(s * 0.40f, s * 0.39f)
            close()
        }
        canvas.drawPath(beam, notePaint)
    }

    private fun drawWeather(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(74, 186, 255), Color.rgb(28, 114, 232), alpha)
        canvas.drawCircle(s * 0.39f, s * 0.40f, s * 0.16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.argb(220, 255, 255, 255) else Color.rgb(255, 210, 48)
        })
        val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(242, 255, 255, 255) }
        canvas.drawCircle(s * 0.43f, s * 0.57f, s * 0.14f, cloudPaint)
        canvas.drawCircle(s * 0.58f, s * 0.53f, s * 0.16f, cloudPaint)
        canvas.drawCircle(s * 0.70f, s * 0.60f, s * 0.11f, cloudPaint)
        canvas.drawRoundRect(RectF(s * 0.32f, s * 0.56f, s * 0.78f, s * 0.71f), s * 0.08f, s * 0.08f, cloudPaint)
    }

    private fun drawFiles(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(250, 252, 255), Color.rgb(235, 240, 248), alpha)
        val folderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, s * 0.25f, 0f, s * 0.76f,
                if (clear) Color.WHITE else Color.rgb(74, 188, 255),
                if (clear) Color.argb(210, 220, 230, 255) else Color.rgb(12, 122, 255),
                Shader.TileMode.CLAMP
            )
        }
        val tab = Path().apply {
            moveTo(s * 0.17f, s * 0.35f)
            lineTo(s * 0.17f, s * 0.28f)
            lineTo(s * 0.42f, s * 0.28f)
            lineTo(s * 0.49f, s * 0.35f)
            close()
        }
        canvas.drawPath(tab, folderPaint)
        canvas.drawRoundRect(RectF(s * 0.17f, s * 0.33f, s * 0.83f, s * 0.74f), s * 0.07f, s * 0.07f, folderPaint)
    }

    private fun drawStore(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(52, 180, 255), Color.rgb(14, 98, 232), alpha)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = s * 0.075f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(s * 0.50f, s * 0.25f, s * 0.28f, s * 0.70f, barPaint)
        canvas.drawLine(s * 0.50f, s * 0.25f, s * 0.72f, s * 0.70f, barPaint)
        canvas.drawLine(s * 0.24f, s * 0.56f, s * 0.76f, s * 0.56f, barPaint)
    }

    private fun drawContacts(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(245, 244, 240), Color.rgb(225, 224, 218), alpha)
        if (!clear) {
            val stripColors = listOf(
                Color.rgb(255, 90, 95),
                Color.rgb(66, 165, 245),
                Color.rgb(102, 187, 106),
                Color.rgb(255, 193, 7)
            )
            stripColors.forEachIndexed { idx, col ->
                val top = idx * (s / 4f)
                canvas.drawRect(s * 0.82f, top, s, top + s / 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(col, alpha) })
            }
        }
        val personPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (clear) Color.WHITE else Color.rgb(122, 128, 138)
        }
        canvas.drawCircle(s * 0.43f, s * 0.39f, s * 0.12f, personPaint)
        canvas.drawArc(RectF(s * 0.22f, s * 0.53f, s * 0.64f, s * 0.82f), 180f, 180f, true, personPaint)
    }

    private fun drawWallet(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(34, 36, 42), Color.rgb(18, 20, 24), alpha)
        val cards = listOf(
            Color.rgb(52, 152, 219),
            Color.rgb(241, 196, 15),
            Color.rgb(46, 204, 113),
            Color.rgb(231, 76, 60)
        )
        cards.forEachIndexed { idx, col ->
            val top = s * (0.20f + idx * 0.10f)
            canvas.drawRoundRect(
                RectF(s * 0.16f, top, s * 0.84f, s * 0.78f),
                s * 0.06f, s * 0.06f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (clear) Color.argb(180 + idx * 15, 255, 255, 255) else col }
            )
        }
    }

    private fun drawVideo(canvas: Canvas, s: Float, alpha: Int, clear: Boolean) {
        fillLinearBg(canvas, s, Color.rgb(255, 68, 86), Color.rgb(200, 22, 42), alpha)
        val play = Path().apply {
            moveTo(s * 0.38f, s * 0.30f)
            lineTo(s * 0.72f, s * 0.50f)
            lineTo(s * 0.38f, s * 0.70f)
            close()
        }
        canvas.drawPath(play, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
