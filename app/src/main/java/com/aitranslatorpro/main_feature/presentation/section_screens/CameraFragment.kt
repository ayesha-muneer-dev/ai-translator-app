package com.aitranslatorpro.main_feature.presentation.section_screens

import com.aitranslatorpro.utilis.setFlag
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentCameraBinding
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.main_feature.domain.view_model.CameraViewModel
import com.aitranslatorpro.main_feature.domain.view_model.LanguagePairViewModel
import com.aitranslatorpro.main_feature.domain.view_model.ScanState
import com.aitranslatorpro.utilis.decodeBitmap
import com.aitranslatorpro.utilis.navigateTo
import com.aitranslatorpro.utilis.openChooseLanguage
import com.aitranslatorpro.utilis.toast
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Camera translator: shows the live camera, reads the text from a photo or a gallery picture
 * (ML Kit OCR) and opens the Text translator with that text.
 */
class CameraFragment : Fragment() {

    private val viewModel: CameraViewModel by viewModel()
    private val pairViewModel: LanguagePairViewModel by viewModel()

    private var imageCapture: ImageCapture? = null

    private var _binding: FragmentCameraBinding? = null
    private val binding get() = _binding!!

    private val requestCamera = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera() else toast(R.string.camera_permission_denied)
    }

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) readFromGallery(uri) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCameraBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupNavigation()
        setupActions()
        observeViewModels()
        if (hasCameraPermission()) startCamera() else requestCamera.launch(Manifest.permission.CAMERA)
        // Keep the background edge-to-edge and pad the content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun setupNavigation() {
        binding.btnSourceLanguage.setOnClickListener { openChooseLanguage(true) }
        binding.btnTargetLanguage.setOnClickListener { openChooseLanguage(false) }
    }

    private fun setupActions() {
        binding.btnSwapLanguages.setOnClickListener { pairViewModel.swap() }
        binding.btnShutter.setOnClickListener { takePhoto() }
        binding.btnGallery.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    private fun observeViewModels() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    pairViewModel.languages.collect { (source, target) ->
                        binding.tvSourceLanguage.text = source.localizedName
                        binding.ivSourceFlag.setFlag(source)
                        binding.tvTargetLanguage.text = target.localizedName
                        binding.ivTargetFlag.setFlag(target)
                    }
                }
                launch { viewModel.state.collect(::render) }
            }
        }
    }

    private fun render(state: ScanState) {
        val reading = state == ScanState.Reading
        binding.btnShutter.isEnabled = !reading
        binding.btnGallery.isEnabled = !reading
        when (state) {
            ScanState.Idle -> Unit
            ScanState.Reading -> toast(R.string.camera_reading_text)
            is ScanState.Found -> {
                viewModel.consume()
                navigateTo(
                    R.id.textTranslatorFragment,
                    bundleOf(
                        TextTranslatorFragment.ARG_TEXT to state.text,
                        TextTranslatorFragment.ARG_KIND to SavedKind.CAMERA.name
                    )
                )
            }
            ScanState.NoText -> {
                viewModel.consume()
                toast(R.string.camera_no_text)
            }
            ScanState.Failed -> {
                viewModel.consume()
                toast(R.string.camera_failed)
            }
        }
    }

    private fun hasCameraPermission() = ContextCompat.checkSelfPermission(
        requireContext(), Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    private fun startCamera() {
        val context = requireContext()
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (_binding == null) return@addListener
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = binding.previewView.surfaceProvider
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            try {
                provider.unbindAll()
                provider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture
                )
                imageCapture = capture
            } catch (e: Exception) {
                toast(R.string.camera_start_failed)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun takePhoto() {
        val capture = imageCapture
        if (capture == null) {
            if (!hasCameraPermission()) requestCamera.launch(Manifest.permission.CAMERA)
            return
        }
        capture.takePicture(
            ContextCompat.getMainExecutor(requireContext()),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val rotation = image.imageInfo.rotationDegrees
                    val bitmap = image.toBitmap()
                    image.close()
                    if (_binding != null) viewModel.recognize(bitmap, rotation)
                }

                override fun onError(exception: ImageCaptureException) {
                    if (_binding != null) toast(R.string.camera_failed)
                }
            }
        )
    }

    private fun readFromGallery(uri: Uri) {
        val bitmap = requireContext().decodeBitmap(uri)
        if (bitmap == null) toast(R.string.camera_failed) else viewModel.recognize(bitmap, 0)
    }


    override fun onDestroyView() {
        super.onDestroyView()
        imageCapture = null
        _binding = null
    }

}
