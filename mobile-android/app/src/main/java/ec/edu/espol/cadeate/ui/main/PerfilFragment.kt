package ec.edu.espol.cadeate.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R
import ec.edu.espol.cadeate.databinding.FragmentPerfilBinding
import ec.edu.espol.cadeate.databinding.ItemDatoPerfilBinding
import ec.edu.espol.cadeate.domain.model.Rol
import ec.edu.espol.cadeate.ui.auth.LoginActivity
import ec.edu.espol.cadeate.util.SesionManager

/** Perfil del usuario en sesión (igual para los tres roles). */
class PerfilFragment : Fragment(R.layout.fragment_perfil) {

    private var _binding: FragmentPerfilBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentPerfilBinding.bind(view)

        val main = requireActivity() as MainActivity
        val usuario = main.usuario
        val primerNombre = usuario.nombre.trim().substringBefore(' ')

        binding.tvInicial.text = primerNombre.take(1).uppercase()
        binding.tvNombre.text = primerNombre

        binding.contenedorDatos.removeAllViews()
        agregarDato(R.drawable.ic_person, R.string.perfil_nombre, usuario.nombre)
        agregarDato(R.drawable.ic_phone, R.string.perfil_telefono, usuario.telefono)
        agregarDato(R.drawable.ic_check_circle, R.string.perfil_rol, usuario.rol.etiqueta)

        if (usuario.rol != Rol.CIUDADANO) {
            for (titulo in listOf(R.string.accion_registrar, R.string.accion_mis_reportes)) {
                binding.contenedorDatos.addView(Button(requireContext()).apply {
                    setText(titulo)
                    setOnClickListener { main.navegarA(Destino.Pantalla(titulo)) }
                })
            }
        }

        binding.btnCerrarSesion.setOnClickListener {
            SesionManager(requireContext()).cerrar()
            startActivity(
                Intent(requireContext(), LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        }
    }

    private fun agregarDato(@DrawableRes icono: Int, @StringRes etiqueta: Int, valor: String) {
        val item = ItemDatoPerfilBinding.inflate(
            LayoutInflater.from(requireContext()), binding.contenedorDatos, false
        )
        item.ivIcono.setImageResource(icono)
        item.tvEtiqueta.setText(etiqueta)
        item.tvValor.text = valor
        binding.contenedorDatos.addView(item.root)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
