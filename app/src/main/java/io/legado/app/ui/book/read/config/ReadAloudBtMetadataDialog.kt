package io.legado.app.ui.book.read.config

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import io.legado.app.R
import io.legado.app.base.BasePrefDialogFragment
import io.legado.app.lib.prefs.fragment.PreferenceFragment
import io.legado.app.lib.theme.backgroundColor
import io.legado.app.lib.theme.primaryColor
import io.legado.app.utils.setEdgeEffectColor
import io.legado.app.utils.setLayout

/**
 * 车机蓝牙显示字段映射设置
 *
 * 手机通过蓝牙 AVRCP 只能给车机发 歌名/歌手/专辑/流派/曲目号 这几个槽位,
 * 这里让用户决定每个槽位放 书名/章节名/当前段落/作者/进度 中的哪一个。
 */
class ReadAloudBtMetadataDialog : BasePrefDialogFragment() {
    private val preferTag = "readAloudBtMetadataPreferTag"

    override fun onStart() {
        super.onStart()
        dialog?.window?.run {
            setBackgroundDrawableResource(R.color.transparent)
            setLayout(0.9f, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = LinearLayout(requireContext())
        view.setBackgroundColor(requireContext().backgroundColor)
        view.id = R.id.tag1
        container?.addView(view)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        var preferenceFragment = childFragmentManager.findFragmentByTag(preferTag)
        if (preferenceFragment == null) preferenceFragment = BtMetadataPreferenceFragment()
        childFragmentManager.beginTransaction()
            .replace(view.id, preferenceFragment, preferTag)
            .commit()
    }

    class BtMetadataPreferenceFragment : PreferenceFragment() {

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            addPreferencesFromResource(R.xml.pref_read_aloud_bt_metadata)
        }

        override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
            super.onViewCreated(view, savedInstanceState)
            listView.setEdgeEffectColor(primaryColor)
        }
    }
}
