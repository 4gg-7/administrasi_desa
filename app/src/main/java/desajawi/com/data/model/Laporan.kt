package desajawi.com.data.model

data class Laporan(
    val id: String = "",
    val idWarga: String = "",
    val namaWarga: String = "Warga Desa",
    val wargaProfilePic: String = "",
    val judul: String = "",
    val deskripsi: String = "",
    val kategori: String = "",
    val fotoUrl: String = "",
    val fotoUrls: List<String> = emptyList(),
    val status: String = "Terkirim",
    val sukaCount: Long = 0, // Menggunakan Long untuk akurasi counter Firebase
    val komentarCount: Long = 0, // Menggunakan Long untuk akurasi counter Firebase
    val timestamp: Long = System.currentTimeMillis(),
    val likes: Map<String, Boolean> = emptyMap()
)
