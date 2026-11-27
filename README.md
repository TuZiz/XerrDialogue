# XerrDialogue

为 Typewriter 对话提供 Xerr 像素风 HUD。每条对白可以选择布局，并配置页码、输入提示和继续按钮文案。扩展可独立使用，示例包含一套通用深蓝底板。

XerrDialogue is a Typewriter extension that renders spoken dialogue in Xerr HUD layouts.

## 对话预览 / Dialogue preview

**中文**

![中文观星台对话，含页码、按键提示和继续操作](docs/demo-zh.png)

**English**

![English observatory dialogue with a page counter, input hint, and continue prompt](docs/demo-en.png)

两张图均使用仓库附带的 Xerr 布局和贴图离线渲染。英文文案来自隔离服验证，中文展示同一段对白的本地化效果。

Both previews were rendered offline using the included Xerr layout and texture. The English dialogue comes from the test server run, and the Chinese preview shows a translation of the same dialogue.

## 兼容版本

已针对 **Purpur 26.3-2655 / Java 25 / Typewriter 0.9.0-beta-177 / Basic 0.9.0 / Xerr 2.3.0** 构建。Typewriter 的 beta 扩展格式有版本依赖，升级前请核对引擎版本。

## 安装

1. 安装匹配的 Typewriter、Basic 和 Xerr。将 `XerrDialogue-0.1.0.jar` 放入 `plugins/Typewriter/extensions/`。
2. 将 `examples/xerr/core/` 下的示例文件合并到 `plugins/Xerr/core/`。
3. 正常重启，按服务器现有流程生成并下发 Xerr 资源包。使用 CraftEngine 合包的服务器需要将 Xerr 的生成结果纳入合包。
4. 在 Typewriter 添加类型 `tuziz_xerr_spoken`，与普通对白一样选择说话者、填写对白并连接触发器。`examples/typewriter/pages/` 提供两段可复制到 Typewriter 页面目录的示例，接到自己的交互入口即可试用。

## 对话字段

| 字段 | 用途 |
| --- | --- |
| `layout` | Xerr 布局 ID，默认 `xerrdialogue_spoken` |
| `text` | Typewriter 文本变量，示例布局支持两行，使用真实换行。HUD 使用纯文字，聊天回退保留 MiniMessage 样式 |
| `duration` | 展开正文的时间，单位毫秒。0 表示直接显示 |
| `leftClick` | 是否允许左键推进，默认开启。潜行是确认键 |
| `step` | 页码，可留空，例如 `1 / 2` |
| `controls`、`reveal`、`hint` | 操作说明、展开正文提示、继续提示。留空使用英文默认值 |

左键或潜行第一次展开尚未读完的正文，再按一次继续。启用左键时，对话期间会接管本玩家的主手挥动和左键攻击。缺少 Xerr、布局或客户端资源包时，使用 Basic 的原生对白。运行中失去布局或正文超出示例容量时，则转到聊天显示完整正文。示例容量为正文两行、每行最多 26 个 Unicode 码点，具体观感取决于字体和字符宽度。

自定义布局可以读取 `speaker`、`line1`、`line2`、`step`、`controls` 和 `hint`。示例的提示和页码采用独立的左右对齐位置。第三方字体、插件、原服务端素材与配置由使用方自行提供。

## 构建

在测试版本的本地 Purpur 服务端安装所需插件并完成一次依赖初始化。准备 Python 3.10+ 和 PATH 上的 JDK 25，然后运行：

```text
python build.py --server /path/to/purpur
```

产物位于 `build/XerrDialogue-0.1.0.jar`。构建读取本机已安装的 API 和 Basic 编辑器字段结构。产物只包含扩展自身的类和 Typewriter 扩展描述，不包含依赖 JAR。上游的正式开发工作流见 [Typewriter 扩展文档](https://docs.typewritermc.com/develop/extensions)。

## 许可证

本仓库源码和示例采用 [MIT](LICENSE)。Typewriter 和 Xerr 是独立项目，分别适用其自身许可。XerrDialogue 由 TuZiz 独立维护。
