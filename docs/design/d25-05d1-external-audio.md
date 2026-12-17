# D25.05D1 — 外置音频资源

2026-12-17。基于 C2 修复分支 `72fc967d96df3a588142fb5e75bd3f406588cfbe` 开发；C2 CI #242 因 Windows 换行导致负向测试未实际删除 manifest 键而失败，已修复，CI #243 待确认。D1 新 CI 待验收，不修改正式声音素材。

## 配置

在现有 art 文件中可选声明：

```properties
audio.track.BATTLE=audio/battle.wav
audio.rain=audio/rain.wav
audio.cue.HIT=audio/hit.wav
audio.skill.slash=audio/slash.wav
```

各文件必须列在 manifest assets 中，只从已选内容源读取。track 支持 TITLE/VILLAGE/TRAIL/TEMPLE/BATTLE/ENDING；cue 为现有 StoryAudioPlan.Cue 枚举；skill 使用已学习或敌方引用的武学稳定 ID。未声明的槽继续使用原合成音频；显式声明却缺失或非法则拒绝加载整包，不能静默降级为默认音频。未知键、重复键、越界路径仍走原校验。具体武学命中声音优先于通用命中 cue；SILENT 优先于所有武学音频。跳过回放、未执行指令不触发音效。现有音乐路由、雨声音量、静音及场景切换保持不变。

## 格式和生命周期

第一版只接受标准 44 字节 RIFF/WAVE 头、16-bit PCM little endian、mono/stereo、8000..48000Hz，fmt chunk 长度16，紧接 data，无其他 metadata chunk。验证长度、采样率、通道、字节率、帧对齐和非空数据。不是任意 WAV 解码器，不支持 MP3/OGG、浮点 WAV、扩展格式、附加 chunk；素材制作时需导出符合约定的文件。音乐/雨声每文件上限32MiB，短音效每文件1MiB，同一路径有音效绑定时采用较小上限；不同文件的原始字节总上限96MiB（不是 JVM/native 峰值内存上限）。加载阶段无 GL、声卡、native 依赖。相同路径原始 bytes 只加载一次；后续内存 FileHandle 快照独立，按原 GeneratedWaveFile 生命周期可重复打开流，不保留磁盘句柄。Music 循环，Sound 短音；指定武学同一路径共享 Sound 对象。通用 cue 和 Music 各槽仍分别拥有 backend 对象。静音停止包括武学独立音效，关闭或 backend 异常释放所有已创建对象。音频设备异常仍降级为无声，不改变战斗/地图规则。

## 验收

StoryAudioAssetsTest 使用临时外置包与程序生成的测试 WAV，验证不同路由、默认回退、SILENT、未执行技能、资源快照、独立重开流、缺失/未声明/非法路径与未知键、重复键、格式错、截断、大小上限及双声道。沿用原 GeneratedWaveFileTest 与 StoryAudioTest。未进行真实音频设备或听感验收，未引入正式配乐。下一步 D25.05D2 表现数据独立配置及场景音频映射，后续评估剧情音效指令；不声称任意剧情音效已可由脚本触发。第一章成品前不开始第二章，不发布 RC2。
