package com.example.yunshu.ui

import com.example.yunshu.R
import com.example.yunshu.net.Repo
import com.google.android.material.chip.ChipGroup
import org.json.JSONObject

/** 企业邮箱：收件箱 / 发件箱，读信即标记已读，可写新邮件 */
class MailActivity : CollabListActivity() {

    private var box = "inbox"
    private var receiverId = 0L

    override fun titleRes() = R.string.collab_mail_title

    override fun newTextRes() = R.string.collab_mail_new

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_inbox, true) {
            box = "inbox"
            reload()
        }
        addChip(group, R.string.collab_sent) {
            box = "outbox"
            reload()
        }
    }

    override suspend fun fetch(): List<LineRow> = Repo.mails(this, box).map { item ->
        val unread = box == "inbox" && item.readFlag == 0
        LineRow(
            title = item.subject,
            sub = getString(
                R.string.collab_mail_sub,
                if (box == "inbox") item.senderName else item.receiverName,
                item.createTime
            ),
            trailing = if (unread) getString(R.string.collab_unread) else "",
            onClick = {
                runTask {
                    val detail = Repo.mailDetail(this, item.id)
                    showDetail(detail.subject, detail.content)
                    if (unread) reload()
                }
            }
        )
    }

    override fun onCreateItem() {
        receiverId = 0L
        FormDialog(this, R.string.collab_mail_new)
            .picker(R.string.collab_field_receiver) { edit ->
                pickContact { contact ->
                    receiverId = contact.id
                    edit.setText(contact.label)
                }
            }
            .text(R.string.collab_field_subject)
            .area(R.string.collab_field_body)
            .show { v ->
                val subject = v[1]
                if (receiverId == 0L) {
                    toast(getString(R.string.collab_need_receiver))
                    return@show
                }
                if (subject.isBlank()) {
                    toast(getString(R.string.collab_need_subject))
                    return@show
                }
                val body = JSONObject()
                    .put("receiverId", receiverId)
                    .put("subject", subject)
                    .put("content", v[2])
                runTask {
                    Repo.sendMail(this, body)
                    toast(getString(R.string.collab_sent_ok))
                    box = "outbox"
                    reload()
                }
            }
    }
}
