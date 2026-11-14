package ec.edu.espol.cadeate.ui.main

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import ec.edu.espol.cadeate.R

/** Pantalla temporal "Próximamente" para las secciones que aún no se implementan. */
class PlaceholderFragment : Fragment(R.layout.fragment_placeholder) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<TextView>(R.id.tvTituloPlaceholder).text =
            requireArguments().getString(ARG_TITULO)
    }

    companion object {
        private const val ARG_TITULO = "titulo"

        fun nueva(titulo: String) = PlaceholderFragment().apply {
            arguments = Bundle().apply { putString(ARG_TITULO, titulo) }
        }
    }
}
