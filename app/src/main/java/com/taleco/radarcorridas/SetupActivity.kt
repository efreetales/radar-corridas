package com.taleco.radarcorridas

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

/** Um passo do primeiro uso: o que liberar, por quê, e como conferir se já está liberado. */
enum class Passo(val icone: Int, val nome: String, val titulo: String, val porque: String, val botao: String) {
    LEITURA(R.drawable.ic_verified_user, "Leitura de ofertas", "Deixe o Radar ler as ofertas",
        "O Android chama isso de Acessibilidade. Na lista, toque em Radar Corridas e ative.", "Abrir Acessibilidade"),
    LOCALIZACAO(R.drawable.ic_location_on, "Localização", "Libere a localização",
        "Para avisar os radares e registrar o percurso das corridas.", "Permitir localização"),
    SEMPRE(R.drawable.ic_near_me, "Localização o tempo todo", "Escolha \"Permitir o tempo todo\"",
        "Assim o Radar segue avisando com a Uber aberta na frente.", "Abrir permissão"),
    NOTIFICACOES(R.drawable.ic_notifications, "Notificações", "Permita as notificações",
        "O Android exige um aviso fixo enquanto o GPS está ligado. Os alertas de possível multa também chegam por ele.", "Permitir notificações"),
    BATERIA(R.drawable.ic_battery, "Bateria", "Tire a economia de bateria",
        "Sem isso, o Android pode desligar o Radar no meio do turno.", "Liberar");

    /** O passo existe nesta versão do Android? */
    fun aplica(): Boolean = when (this) {
        SEMPRE -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        NOTIFICACOES -> Build.VERSION.SDK_INT >= 33
        else -> true
    }

    fun ok(ctx: Context): Boolean {
        fun has(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
        return when (this) {
            LEITURA -> RadarService.instance != null
            LOCALIZACAO -> has(Manifest.permission.ACCESS_FINE_LOCATION)
            SEMPRE -> !aplica() || has(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            NOTIFICACOES -> !aplica() || has(Manifest.permission.POST_NOTIFICATIONS)
            BATERIA -> ctx.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(ctx.packageName) ?: true
        }
    }

    companion object {
        fun aplicaveis() = entries.filter { it.aplica() }
        fun faltando(ctx: Context) = aplicaveis().filter { !it.ok(ctx) }
    }
}

/**
 * Primeiro uso: um passo por tela até o Radar funcionar. Cada passo avança sozinho quando
 * a permissão volta liberada; dá para pular qualquer um e terminar depois pelo início.
 */
class SetupActivity : AppCompatActivity() {

    companion object {
        /** Abre direto num passo (o primeiro que falta), sem a tela de boas-vindas. */
        const val EXTRA_DIRETO = "direto"
    }

    private lateinit var prefs: Prefs
    private lateinit var scroll: ScrollView
    private val passos = Passo.aplicaveis()
    /** -1 = boas-vindas; passos.size = fim. */
    private var atual = -1
    private val pulados = mutableSetOf<Passo>()
    private var ajudaAberta = false

    override fun onCreate(savedInstanceState: Bundle?) {
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(Ui.modo(this))
        super.onCreate(savedInstanceState)
        Ui.atualizar(this)
        prefs = Prefs(this)
        prefs.configuracaoVista = true
        scroll = ScrollView(this).apply { setBackgroundColor(Ui.BG); isFillViewport = true }
        setContentView(scroll)
        atual = savedInstanceState?.getInt("atual") ?: if (intent.getBooleanExtra(EXTRA_DIRETO, false)) proximo(-1) else -1
        mostrar()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putInt("atual", atual)
    }

    override fun onResume() {
        super.onResume()
        avancarSeLiberado()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        avancarSeLiberado()
    }

    /** Próximo passo depois de [de] que ainda falta e não foi pulado; passos.size se acabou. */
    private fun proximo(de: Int): Int {
        for (i in (de + 1) until passos.size) if (!passos[i].ok(this) && passos[i] !in pulados) return i
        return passos.size
    }

    private fun avancarSeLiberado() {
        if (atual in passos.indices && passos[atual].ok(this)) { atual = proximo(atual); ajudaAberta = false; mostrar() }
        else if (atual == passos.size) mostrar()   // a tela final lista o que ainda falta
    }

    /** Mostra a tela do passo atual (para os prints e para o teste). */
    fun irPara(i: Int) { atual = i; mostrar() }

    private fun mostrar() {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(20), dp(24), dp(32))
        }
        when {
            atual < 0 -> boasVindas(col)
            atual >= passos.size -> fim(col)
            else -> passo(col, passos[atual])
        }
        scroll.removeAllViews()
        scroll.addView(col, android.widget.FrameLayout.LayoutParams(android.widget.FrameLayout.LayoutParams.MATCH_PARENT, android.widget.FrameLayout.LayoutParams.MATCH_PARENT))
        scroll.scrollTo(0, 0)
    }

    // ---------- Telas ----------

    private fun boasVindas(col: LinearLayout) {
        col.addView(espaco())
        col.addView(selo(R.drawable.ic_radar))
        col.addView(texto("Vamos deixar o Radar pronto", 30f, Ui.TEXT, bold = true), lp(top = 24))
        col.addView(texto("Em cima de cada oferta, ele mostra se a corrida compensa. Só lê a oferta: nunca aceita nem recusa por você.", 18f, Ui.MUTED), lp(top = 12))
        col.addView(texto("${passos.size} passos · uns 2 minutos", 16f, Ui.ACCENT, bold = true), lp(top = 20))
        col.addView(espaco())
        col.addView(botao("Começar") { atual = proximo(-1); mostrar() }, lp(top = 24))
        col.addView(botaoTexto("Fazer depois") { finish() }, lp(top = 8))
    }

    private fun passo(col: LinearLayout, p: Passo) {
        col.addView(progresso(), lp())
        col.addView(espaco())
        col.addView(selo(p.icone))
        col.addView(texto(p.titulo, 30f, Ui.TEXT, bold = true), lp(top = 24))
        col.addView(texto(p.porque, 18f, Ui.MUTED), lp(top = 12))
        if (p == Passo.LEITURA && Build.VERSION.SDK_INT >= 33) ajudaBloqueada(col)
        col.addView(espaco())
        col.addView(botao(p.botao) { agir(p) }, lp(top = 24))
        col.addView(botaoTexto("Pular este passo") { pulados += p; atual = proximo(atual); ajudaAberta = false; mostrar() }, lp(top = 8))
    }

    /** Android 13+ bloqueia a Acessibilidade de apps instalados fora da loja até liberar as "configurações restritas". */
    private fun ajudaBloqueada(col: LinearLayout) {
        col.addView(botaoTexto(if (ajudaAberta) "Esconder ajuda" else "A opção aparece bloqueada?", alinharInicio = true) {
            ajudaAberta = !ajudaAberta; mostrar()
        }, lp(top = 12))
        if (!ajudaAberta) return
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = redondo(Ui.SURFACE, 16f)
        }
        box.addView(texto("Abra os dados do app, toque nos três pontinhos no alto e em \"Permitir configurações restritas\". Depois volte aqui e toque em Abrir Acessibilidade.", 16f, Ui.TEXT))
        box.addView(botaoSecundario("Abrir dados do app") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }, lp(top = 12))
        col.addView(box, lp(top = 4))
    }

    private fun fim(col: LinearLayout) {
        val faltam = Passo.faltando(this)
        col.addView(espaco())
        col.addView(selo(if (faltam.isEmpty()) R.drawable.ic_check_circle else R.drawable.ic_warning))
        if (faltam.isEmpty()) {
            col.addView(texto("Tudo pronto", 30f, Ui.TEXT, bold = true), lp(top = 24))
            col.addView(texto("Abra a Uber ou a 99. O cartão aparece em cima de cada oferta, com as cores de ruim, médio e bom.", 18f, Ui.MUTED), lp(top = 12))
            col.addView(espaco())
            col.addView(botao("Ver um cartão de exemplo") { RadarService.instance?.showTestCard() }, lp(top = 24))
            col.addView(botaoTexto("Ir para o início") { finish() }, lp(top = 8))
        } else {
            col.addView(texto("Quase pronto", 30f, Ui.TEXT, bold = true), lp(top = 24))
            col.addView(texto(if (Passo.LEITURA in faltam) "Sem a leitura de ofertas o cartão não aparece. O início do Radar lembra você do que falta."
                else "O cartão já funciona. Radares e registro das corridas precisam do que falta.", 18f, Ui.MUTED), lp(top = 12))
            val lista = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(8), dp(18), dp(8))
                background = redondo(Ui.SURFACE, 16f)
            }
            for (p in Passo.aplicaveis()) lista.addView(itemLista(p, p.ok(this)))
            col.addView(lista, lp(top = 20))
            col.addView(espaco())
            col.addView(botao("Liberar o que falta") { pulados.clear(); atual = proximo(-1); mostrar() }, lp(top = 24))
            col.addView(botaoTexto("Ir para o início") { finish() }, lp(top = 8))
        }
    }

    private fun agir(p: Passo) {
        when (p) {
            Passo.LEITURA -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            Passo.LOCALIZACAO -> ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 10)
            Passo.SEMPRE -> if (!Passo.LOCALIZACAO.ok(this)) ActivityCompat.requestPermissions(this,
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 10)
                else ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 11)
            Passo.NOTIFICACOES -> ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 12)
            Passo.BATERIA -> try {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
    }

    // ---------- Peças ----------

    /** "Passo 2 de 5" e uma barra em segmentos. */
    private fun progresso(): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(texto("Passo ${atual + 1} de ${passos.size}", 15f, Ui.MUTED, bold = true))
        val barra = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in passos.indices) {
            barra.addView(View(this).apply { background = redondo(if (i <= atual) Ui.ACCENT else Ui.LINE, 3f) },
                LinearLayout.LayoutParams(0, dp(6), 1f).apply { if (i > 0) leftMargin = dp(6) })
        }
        box.addView(barra, lp(top = 10))
        return box
    }

    private fun itemLista(p: Passo, ok: Boolean): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(52)
        }
        row.addView(icone(if (ok) R.drawable.ic_check_circle else R.drawable.ic_close, 24, if (ok) Ui.ACCENT else Ui.MUTED),
            LinearLayout.LayoutParams(dp(24), dp(24)).apply { rightMargin = dp(14) })
        row.addView(texto(p.nome, 17f, if (ok) Ui.TEXT else Ui.MUTED))
        return row
    }

    /** Ícone grande do passo, num círculo com a cor de destaque bem suave. */
    private fun selo(res: Int): View {
        val box = android.widget.FrameLayout(this)
        val c = Ui.ACCENT
        box.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(if (Ui.escuro) 36 else 28, Color.red(c), Color.green(c), Color.blue(c)))
        }
        box.addView(icone(res, 40, c), android.widget.FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER))
        box.layoutParams = LinearLayout.LayoutParams(dp(80), dp(80))
        return box
    }

    /** Espaço elástico: empurra os botões para a parte de baixo da tela, perto do polegar. */
    private fun espaco() = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, 0, 1f).apply { topMargin = dp(16) } }

    private fun icone(res: Int, sizeDp: Int, cor: Int) = ImageView(this).apply {
        setImageResource(res)
        imageTintList = ColorStateList.valueOf(cor)
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
    }

    private fun texto(s: String, size: Float, cor: Int, bold: Boolean = false) = TextView(this).apply {
        textSize = size
        text = s
        setLineSpacing(0f, 1.15f)
        setTextColor(cor)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    /** Botão principal: um por tela, cheio, alto. */
    private fun botao(label: String, onTap: () -> Unit) = MaterialButton(this).apply {
        text = label
        isAllCaps = false
        letterSpacing = 0f
        textSize = 18f
        minHeight = dp(64); minimumHeight = dp(64)
        insetTop = 0; insetBottom = 0
        cornerRadius = dp(16)
        backgroundTintList = ColorStateList.valueOf(Ui.ACCENT)
        setTextColor(if (Ui.escuro) Color.parseColor("#06231B") else Color.WHITE)
        setOnClickListener { onTap() }
    }

    /** Botão secundário: contorno. */
    private fun botaoSecundario(label: String, onTap: () -> Unit) =
        MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = label
            isAllCaps = false
            letterSpacing = 0f
            textSize = 17f
            minHeight = dp(56); minimumHeight = dp(56)
            insetTop = 0; insetBottom = 0
            cornerRadius = dp(14)
            setTextColor(Ui.ACCENT)
            strokeColor = ColorStateList.valueOf(Ui.ACCENT)
            setOnClickListener { onTap() }
        }

    /** Botão terciário: só texto (pular, fazer depois, ajuda). */
    private fun botaoTexto(label: String, alinharInicio: Boolean = false, onTap: () -> Unit) =
        MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = label
            isAllCaps = false
            letterSpacing = 0f
            textSize = 17f
            minHeight = dp(56); minimumHeight = dp(56)
            insetTop = 0; insetBottom = 0
            setTextColor(if (alinharInicio) Ui.ACCENT else Ui.MUTED)
            if (alinharInicio) { gravity = Gravity.START or Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, 0) }
            setOnClickListener { onTap() }
        }

    private fun redondo(cor: Int, raioDp: Float) = GradientDrawable().apply { setColor(cor); cornerRadius = dp(raioDp).toFloat() }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(top) }
}
