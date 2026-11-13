package ec.edu.espol.cadeate.ui.bienvenida

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import ec.edu.espol.cadeate.databinding.ActivityBienvenidaBinding
import ec.edu.espol.cadeate.ui.auth.LoginActivity
import ec.edu.espol.cadeate.ui.main.MainActivity
import ec.edu.espol.cadeate.util.SesionManager

/** Pantalla de inicio (splash con botón "Comenzar"). Es la actividad LAUNCHER. */
class BienvenidaActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Si ya hay sesión guardada, se salta directo a la pantalla principal.
        if (SesionManager(this).obtener() != null) {
            startActivity(MainActivity.crearIntent(this))
            finish()
            return
        }

        val binding = ActivityBienvenidaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnComenzar.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }
    }
}
