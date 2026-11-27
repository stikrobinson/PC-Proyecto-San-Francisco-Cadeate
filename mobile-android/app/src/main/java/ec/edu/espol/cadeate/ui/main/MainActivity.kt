package ec.edu.espol.cadeate.ui.main

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.databinding.ActivityMainBinding
import ec.edu.espol.cadeate.domain.model.Rol
import ec.edu.espol.cadeate.domain.model.Usuario
import ec.edu.espol.cadeate.ui.bienvenida.BienvenidaActivity
import ec.edu.espol.cadeate.util.SesionManager

/**
 * Contenedor de la pantalla principal. La barra inferior cambia según el rol
 * del usuario en sesión (res/menu/menu_ciudadano | menu_comite | menu_admin).
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    lateinit var usuario: Usuario
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val enSesion = SesionManager(this).obtener()
        if (enSesion == null) {
            startActivity(
                Intent(this, BienvenidaActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
            return
        }
        usuario = enSesion

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
        supportFragmentManager.addOnBackStackChangedListener {
            if (supportFragmentManager.backStackEntryCount == 0) mostrarTituloDeTab()
        }

        binding.bottomNav.inflateMenu(menuPorRol(usuario.rol))
        binding.bottomNav.setOnItemSelectedListener { item ->
            mostrarTab(item.itemId)
            true
        }
        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_inicio
        } else {
            mostrarTituloDeTab()
        }
    }

    /** Llamado por las tarjetas de la pantalla principal. */
    fun navegarA(destino: Destino) {
        when (destino) {
            is Destino.Tab -> binding.bottomNav.selectedItemId = destino.itemId
            is Destino.Pantalla -> {
                val titulo = getString(destino.titulo)

                val fragment = if (destino.titulo == R.string.accion_categorias) {
                    CategoriasFragment()
                } else {
                    PlaceholderFragment.nueva(titulo)
                }

                supportFragmentManager.commit {
                    setReorderingAllowed(true)
                    replace(R.id.contenedor, fragment)
                    addToBackStack(null)
                }

                binding.toolbar.title = titulo
                binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
            }
        }
    }

    fun abrirDetalleReporte(reporteId: Int) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)

            replace(
                R.id.contenedor,
                DetalleReporteFragment.nueva(reporteId)
            )

            addToBackStack("detalle_reporte")
        }

        binding.toolbar.title = "Detalle del reporte"
        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
    }

    fun abrirEdicionReporte(reporteId: Int) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)

            replace(
                R.id.contenedor,
                ReportarFragment.nuevaParaEditar(reporteId)
            )

            addToBackStack("editar_reporte")
        }

        binding.toolbar.title = "Editar reporte"
        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
    }

    private fun mostrarTab(itemId: Int) {
        supportFragmentManager.popBackStack(
            null,
            FragmentManager.POP_BACK_STACK_INCLUSIVE
        )

        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.contenedor, fragmentParaTab(itemId))
        }

        mostrarTituloDeTab(itemId)
    }


    private fun fragmentParaTab(itemId: Int): Fragment = when (itemId) {
        R.id.nav_inicio -> HomeFragment()
        R.id.nav_reportar -> ReportarFragment()
        R.id.nav_reportes -> ReportesFragment()
        R.id.nav_mapa -> MapaFragment()
        R.id.nav_usuarios -> UsuariosFragment()
        R.id.nav_categorias -> CategoriasFragment()
        R.id.nav_contenido -> ContenidoFragment()
        R.id.nav_perfil -> PerfilFragment()
        else -> PlaceholderFragment.nueva(
            binding.bottomNav.menu.findItem(itemId).title.toString()
        )
    }


    private fun mostrarTituloDeTab(
        itemId: Int = binding.bottomNav.selectedItemId
    ) {
        binding.toolbar.title =
            if (itemId == R.id.nav_inicio) {
                getString(R.string.app_name)
            } else {
                binding.bottomNav.menu.findItem(itemId)?.title
                    ?: getString(R.string.app_name)
            }

        binding.toolbar.navigationIcon = null
    }

    private fun menuPorRol(rol: Rol): Int = when (rol) {
        Rol.CIUDADANO -> R.menu.menu_ciudadano
        Rol.COMITE -> R.menu.menu_comite
        Rol.ADMINISTRADOR -> R.menu.menu_admin
    }

    companion object {
        fun crearIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
}
