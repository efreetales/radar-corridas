package com.taleco.radarcorridas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Gera prints das telas (claro e escuro) para conferir antes de publicar. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class TelasTest {
    /** altura > 0: tela inteira do celular (telas que empurram os botões para baixo). */
    private fun shot(v: View, nome: String, altura: Int = 0) {
        val w = if (altura > 0) 1233 else if (v.width > 0) v.width else 1080   // 1233 = 411dp em xxhdpi
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            if (altura > 0) View.MeasureSpec.makeMeasureSpec(altura, View.MeasureSpec.EXACTLY) else View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val h = v.measuredHeight
        v.layout(0, 0, w, h)
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(b).also { it.drawColor(Ui.BG); v.draw(it) }
        val d = File("build/previas"); d.mkdirs()
        File(d, "$nome.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("TELA $nome ${w}x$h")
    }
    private fun telas(tema: String) {
        Prefs(RuntimeEnvironment.getApplication()).tema = tema
        // simula versão nova no GitHub (sem internet no teste)
        RuntimeEnvironment.getApplication().getSharedPreferences("radar", android.content.Context.MODE_PRIVATE).edit()
            .putLong("atualiz_conferiu", System.currentTimeMillis()).putInt("atualiz_num", 83).putString("atualiz_url", "https://x/RadarCorridas.apk").commit()
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val scroll = a.window.decorView.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0) as android.widget.ScrollView
        shot(scroll.getChildAt(0), "inicio_$tema")
        for ((k, n) in listOf("Leitura e permissões" to "leitura", "Voz com o passageiro" to "voz", "Aparência" to "aparencia", "Cartão e ganhos" to "card", "Custos e gastos" to "custos", "Radares de velocidade" to "radares", "Valetas e buracos" to "valetas", "Meus pontos bons" to "pontos", "Eventos de hoje" to "eventos", "Dados" to "dados")) {
            val m = MainActivity::class.java.getDeclaredMethod("showPage", String::class.java); m.isAccessible = true
            m.invoke(a, k)
            shot(scroll.getChildAt(0), "${n}_$tema")
            // Páginas com bloco Avançado: também um print com ele aberto
            val abertos = ArrayList<View>().also { scroll.getChildAt(0).findViewsWithText(it, "Avançado", View.FIND_VIEWS_WITH_TEXT) }
            if (abertos.isNotEmpty()) {
                abertos.forEach { (it.parent?.parent as? View)?.performClick() }
                shot(scroll.getChildAt(0), "${n}_avancado_$tema")
            }
        }
        try { c.pause().stop().destroy() } catch (_: Throwable) { }
    }
    @Test fun aviso() {
        val svc = Robolectric.buildService(RadarService::class.java).get()
        val o = OverlayManager(svc)
        for ((nome, b) in listOf(
            "aviso_evento" to SpeedBanner(null, 34, "Allianz Parque · saída ~23:10 · a 1,2 km", 0xFFC2255C.toInt(), null, 0.4f, sign = "{music_note}", title = "Show de rock no estádio", action = "Waze"),
            "aviso_ponto" to SpeedBanner(null, 28, "Bom até 19:00 · a 800 m", 0xFF5232B8.toInt(), null, 0.6f, sign = "{star}", title = "Shopping Eldorado", action = "Waze"),
        )) {
            o.showSpeed(b)
            val f = OverlayManager::class.java.getDeclaredField("speedView"); f.isAccessible = true
            val v = f.get(o) as View
            shot(v, nome)
            o.hideSpeed()
        }
    }
    /** Configuração guiada do primeiro uso: boas-vindas, cada passo, a ajuda aberta e o final. */
    private fun configuracao(tema: String) {
        Prefs(RuntimeEnvironment.getApplication()).tema = tema
        val c = Robolectric.buildActivity(SetupActivity::class.java).setup()
        val a = c.get()
        val scroll = a.window.decorView.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0) as android.widget.ScrollView
        val h = 2673   // 891dp em xxhdpi
        shot(scroll.getChildAt(0), "config_0_boasvindas_$tema", h)
        val n = Passo.aplicaveis().size
        for (i in 0 until n) { a.irPara(i); shot(scroll.getChildAt(0), "config_${i + 1}_${Passo.aplicaveis()[i].name.lowercase()}_$tema", h) }
        a.irPara(0)
        val ajuda = SetupActivity::class.java.getDeclaredField("ajudaAberta"); ajuda.isAccessible = true; ajuda.set(a, true)
        a.irPara(0); shot(scroll.getChildAt(0), "config_1b_ajuda_$tema", h)
        a.irPara(n); shot(scroll.getChildAt(0), "config_9_fim_$tema", h)
        try { c.pause().stop().destroy() } catch (_: Throwable) { }
    }
    @Test fun configEscuro() = configuracao("escuro")
    @Test fun configClaro() = configuracao("claro")
    @Test fun escuro() = telas("escuro")
    @Test fun claro() = telas("claro")
}
