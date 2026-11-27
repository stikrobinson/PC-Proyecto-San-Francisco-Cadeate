
package ec.edu.espol.cadeate.ui.main

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.databinding.FragmentHomeBinding
import ec.edu.espol.cadeate.databinding.ItemAccionBinding
import ec.edu.espol.cadeate.domain.model.Rol

class HomeFragment : Fragment(R.layout.fragment_home) {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentHomeBinding.bind(view)

        val main = requireActivity() as MainActivity
        val usuario = main.usuario
        val config = usuario.rol.configHome()

        val primerNombre = usuario.nombre.trim().substringBefore(' ')
        binding.tvSaludo.text = getString(R.string.home_saludo, primerNombre)
        binding.tvSubtitulo.setText(config.subtitulo)

        if (usuario.rol == Rol.ADMINISTRADOR) {
            mostrarPanelAdministrador(main)
        } else {
            mostrarPanelUsuario(main, config)
        }
    }

    private fun mostrarPanelAdministrador(main: MainActivity) {
        binding.tvBanner.visibility = View.GONE
        binding.contenedorAcciones.visibility = View.GONE
        binding.llPanelAdmin.visibility = View.VISIBLE

        binding.cardAdminUsuarios.setOnClickListener {
            main.navegarA(Destino.Tab(R.id.nav_usuarios))
        }

        binding.cardAdminCategorias.setOnClickListener {
            main.navegarA(Destino.Tab(R.id.nav_categorias))
        }

        binding.cardAdminContenido.setOnClickListener {
            main.navegarA(Destino.Tab(R.id.nav_contenido))
        }
    }

    private fun mostrarPanelUsuario(
        main: MainActivity,
        config: HomeConfig
    ) {
        binding.llPanelAdmin.visibility = View.GONE
        binding.contenedorAcciones.visibility = View.VISIBLE

        val banner = config.banner

        if (banner != null) {
            binding.tvBanner.visibility = View.VISIBLE
            binding.tvBanner.text = getString(banner.texto, banner.cantidad)
        } else {
            binding.tvBanner.visibility = View.GONE
        }

        binding.contenedorAcciones.removeAllViews()

        config.acciones.forEach { accion ->
            val item = ItemAccionBinding.inflate(
                LayoutInflater.from(requireContext()),
                binding.contenedorAcciones,
                false
            )

            item.ivIcono.setImageResource(accion.icono)

            item.ivIcono.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), accion.colorIcono)
            )

            item.ivIcono.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), accion.colorFondo)
            )

            item.tvTitulo.setText(accion.titulo)
            item.tvDescripcion.setText(accion.descripcion)

            item.root.setOnClickListener {
                main.navegarA(accion.destino)
            }

            binding.contenedorAcciones.addView(item.root)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
