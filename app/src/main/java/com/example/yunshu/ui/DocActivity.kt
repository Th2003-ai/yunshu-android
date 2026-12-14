package com.example.yunshu.ui

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import com.example.yunshu.R
import com.example.yunshu.net.Repo
import com.google.android.material.chip.ChipGroup

/** 文档空间：按分类浏览共享文档，可上传（选手机里的文件）与删除自己上传的 */
class DocActivity : CollabListActivity() {

    private var category: String? = null
    private var pending: Uri? = null

    private val pickFile =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                pending = uri
                askUpload()
            }
        }

    override fun titleRes() = R.string.collab_doc_title

    override fun newTextRes() = R.string.collab_doc_new

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_filter_all, true) {
            category = null
            reload()
        }
        runTask {
            Repo.docCategories(this).forEach { name ->
                addChip(group, 0) {
                    category = name
                    reload()
                }.text = name
            }
        }
    }

    override suspend fun fetch(): List<LineRow> = Repo.docs(this, category).map { item ->
        LineRow(
            title = item.docName,
            sub = listOf(item.category, item.uploaderName, sizeText(item.fileSize))
                .filter { it.isNotBlank() }
                .joinToString(" · "),
            trailing = getString(R.string.collab_download_count, item.downloadCount),
            action = getString(R.string.collab_delete),
            onAction = { confirmDelete(item.id, item.docName) },
            onClick = {
                showDetail(
                    item.docName,
                    listOf(item.fileName, sizeText(item.fileSize), item.remark)
                        .filter { it.isNotBlank() }
                        .joinToString("\n")
                )
            }
        )
    }

    override fun onCreateItem() {
        pickFile.launch(arrayOf("*/*"))
    }

    private fun askUpload() {
        FormDialog(this, R.string.collab_doc_new)
            .text(R.string.collab_field_doc_name)
            .text(R.string.collab_field_category, category ?: "")
            .show { v ->
                val name = v[0]
                if (name.isBlank()) {
                    toast(getString(R.string.collab_need_title))
                    return@show
                }
                val uri = pending ?: return@show
                runTask {
                    Repo.uploadDoc(this, uri, name, v[1])
                    toast(getString(R.string.collab_uploaded))
                    pending = null
                    reload()
                }
            }
    }

    private fun confirmDelete(id: Long, name: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.collab_delete)
            .setMessage(name)
            .setPositiveButton(R.string.collab_delete) { _, _ ->
                runTask {
                    Repo.deleteDoc(this, id)
                    toast(getString(R.string.collab_deleted))
                    reload()
                }
            }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }

    private fun sizeText(bytes: Long): String = when {
        bytes <= 0 -> ""
        bytes < 1024 -> "$bytes B"
        else -> String.format("%.1f KB", bytes / 1024.0)
    }
}
