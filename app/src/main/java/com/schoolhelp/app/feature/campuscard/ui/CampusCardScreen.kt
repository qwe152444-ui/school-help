package com.schoolhelp.app.feature.campuscard.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.designsystem.RecordStatus
import com.schoolhelp.app.core.designsystem.SectionHeader
import com.schoolhelp.app.core.designsystem.StatusMark

/**
 * 校园卡模块——按约定暂停接入真实接口（小灵龙的接口细节未确认），
 * 这里只放一个清楚标注"暂停"的占位页，不展示任何编造的余额或消费记录。
 */
@Composable
fun CampusCardScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().padding(20.dp)) {
        SectionHeader(enLabel = "CAMPUS CARD", cnTitle = "校园卡")
        StatusMark(label = "PAUSED · 暂停接入", status = RecordStatus.BACKGROUND, modifier = Modifier.padding(top = 16.dp))
        Text(
            "校园卡余额与消费记录依赖「小灵龙」App 的接口，目前尚未抓包确认。\n" +
                "确认接口细节后会在这里接入真实数据，之前不会显示编造的余额或消费记录。",
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}
