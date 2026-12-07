# tokaPortal

玩家互傳、公共傳送點、來回傳送、隨機傳送與住家管理。

## 快速教學

### 第一次安裝（管理員）

1. 把插件 jar 放進 `plugins` 資料夾，重新啟動伺服器。
2. 站在重生處輸入 `/portal point set spawn`，玩家就能用 `/spawn` 回來。
3. 站到其他地點輸入 `/portal point set <名稱>`，建立公共傳送點。商店類地點用 `/portal point set <名稱> shopbox`。
4. 要開放隨機傳送，在 `config.yml` 的 `wild.worlds` 填入世界資料夾名稱，再輸入 `/portal reload`。

### 玩家上手

1. 輸入 `/portal` 開啟選單，點選要去的地方。
2. 找朋友：輸入 `/tpa <玩家代號>`，對方輸入 `/tpaccept` 同意。
3. 回到剛才的位置：`/back`；再往回走：`/next`。
4. 到野外：在開放的世界輸入 `/wild`。
5. 不想被打擾：`/dnd on`，結束時 `/dnd off`。

### 住家（管理員）

1. 安裝 tokaRegions，站在允許設定住家的區域。
2. 輸入 `/home set <名稱>`。
3. 用 `/tph <名稱>` 回家；`/home edit` 可編輯或刪除。

## 主要功能

- **傳送選單**：輸入 `/portal` 開啟選單，可選傳送點、SHOPBOX、線上玩家；領地清單由 tokaLand 提供，未就緒時領地傳送停用。
- **玩家互傳**：提出傳送請求，對方在倒數結束前同意即可傳送。管理員可直接傳送。
- **公共傳送點**：管理員在現在的位置建立，全體玩家都能從選單或指令前往。
- **來回傳送**：每次傳送都會記錄，可用 `/back`、`/next` 在前後位置之間移動。
- **隨機傳送**：`/wild` 在指定世界內隨機找安全落點，有冷卻時間。
- **住家**：管理員可設定、編輯、刪除及傳送住家，需安裝 tokaRegions。

## 玩家指令

| 指令 | 說明 |
| --- | --- |
| `/portal` | 開啟傳送選單；`/portal help` 查看所有指令 |
| `/tpa <玩家代號>` | 例：`/tpa Steve`，向 Steve 提出傳送請求；不寫名稱開啟玩家選單 |
| `/tpahere <玩家代號>` | 請對方傳送到你身邊，流程與 `/tpa` 相同，方向相反 |
| `/tpaccept`、`/tpdeny` | 同意／拒絕別人對你的傳送請求 |
| `/tpcancel` | 取消你自己發出的傳送請求 |
| `/dnd [on｜off]` | 勿擾：開啟時別人的傳送請求直接被拒絕，不寫參數切換；只存在記憶體，離線即解除 |
| `/tpauto [on｜off｜default]` | 自動同意別人的 `/tpa`、`/tpahere`：`on` 自動同意、`off` 每次確認、`default` 跟隨伺服器預設（`config.yml` 的 `tpa.auto-accept.default`，預設 false）；不寫參數看目前狀態；勿擾開啟時仍會拒絕；設定存在 `tpa-auto.txt` |
| `/tpr <區域名稱或代碼>` | 傳送到該區域的傳送點，等同 tpr 告示牌；區域要先用 `/region settp` 設定傳送點 |
| `/tpp [傳送點名稱]` | 例：`/tpp spawn`，傳送到公共傳送點；不寫名稱開啟選單 |
| `/spawn` | 前往名為 `spawn` 的重生點 |
| `/back`、`/next` | 返回前一個／前往下一個傳送位置 |
| `/tpl [領地名稱或 UUID]` | 傳送到可使用的領地；`/land list` 查 UUID，名稱重複時請用 UUID |
| `/wild` | 在允許的世界內隨機傳送，並顯示冷卻 |

所有指令都可加 `help` 查看說明，例如 `/tpa help`。

## 管理指令

| 指令 | 用法 | 說明 | 權限 |
| --- | --- | --- | --- |
| `/portal point set` | `/portal point set <名稱> [類型]` | 在目前位置建立公共傳送點；類型 `point`（預設）列於「傳送點列表」，`shopbox` 列於「SHOPBOX 傳送列表」 | `tokaPortal.points.manage` |
| `/portal point del` | `/portal point del <名稱>` | 刪除傳送點（建立者或 OP） | `tokaPortal.points.manage` |
| `/portal legacy list` | `/portal legacy list [頁]` | 列出尚未對應玩家 UUID 的舊名稱住家與傳送點，清單標示類型，主控台可用 | OP |
| `/portal legacy claim` | `/portal legacy claim <名稱> <玩家>` | 把該舊名稱的住家與傳送點全部交給指定玩家，有爭議的也可用此指令處理 | OP |
| `/tpw` | `/tpw <世界名稱>` | 傳送到世界的安全出生點，世界未載入會先載入 | OP |
| `/home`、`/tph` | `/home [list｜set｜del｜edit] [名稱]`、`/tph [名稱]` | 住家管理與傳送 | OP 或管理員身分 |

`tokaPortal.points.manage` 預設只有 OP。傳送點名稱不可使用 `reserved-names` 內的字。
## 玩家傳送（/tpa）

請求不會彈出視窗打斷對方：對方螢幕頂端出現倒數條（與重啟、清理倒數相同的做法，有 tokaDisplay 用其訊息列，否則用動作列），寫明誰想傳送，以及 `/tpaccept` 同意、`/tpdeny` 拒絕。
倒數結束請求作廢，並通知發送者；雙方任一方離線、插件停用或重新載入，請求與倒數條都會結束。每位玩家同時只有一個待處理的請求，也只能發出一個；不能對自己發。
設定 `tpa.request.window: true` 可另外彈出同意視窗（舊做法）。

勿擾中的玩家收不到請求，發送者只會看到「對方勿擾中」。一般玩家每次最多開 `dnd.max-minutes` 分鐘，到時自動關閉；有 `tokaportal.dnd.unlimited` 不限時間。勿擾不影響自己發請求。

| 層級 | 條件（任一） | 行為 |
| --- | --- | --- |
| 一般 | 其餘玩家 | 請求，對方同意才傳送，受勿擾影響 |
| 強制 | 權限 `tokaportal.tpa.force`，或贊助者身分 `toka.identity.sponsor` | 不徵求同意；對方頂端倒數 `tpa.force.delay-seconds` 秒，期間可用 `/tpdeny` 阻止，否則傳送；不受勿擾阻擋 |
| 靜默 | 權限 `tokaportal.tpa.silent`，或 OP／管理員身分 `toka.identity.admin` | 立刻傳送，不通知對方、沒有倒數、不受勿擾影響；抵達後隱身 `tpa.silent.invisible-seconds` 秒 |

強制與靜默只用在 `/tpa`；`/tpahere` 所有人都需對方同意。`tokaportal.tpa.silent` 預設 OP，`tokaportal.tpa.force`、`tokaportal.dnd.unlimited` 預設無人；身分群組要用節點授權時，把節點加進該群組即可。
所有傳送都經過 `Portal.portal(...)`，`PlayerPortalEvent` 照常觸發，其他插件的限制仍有效。

## 住家與傳送點擁有者 UUID

住家以玩家 UUID 為擁有者，改名後仍找得到；`ownerName` 只是最後已知名稱，玩家登入時自動更新，`creator` 欄位照寫同樣的名稱，舊版 jar 仍可讀取。
舊資料只有名稱，啟動時會在背景依序以線上玩家、選用的 tokaProfiles／tokaEconomy、伺服器玩家檔對應 UUID，結果寫在後台。
查不到的住家維持「僅名稱」，同名玩家登入時自動取回；若同名已有不同玩家的住家則視為爭議，不自動處理，請用 `/portal legacy` 指令處理。
公共傳送點採同樣規則：沒有 `owner` 的舊點依同樣順序解析並寫入 `owner`，`creator` 照寫為最後已知名稱；刪除等擁有者判斷有 `owner` 時以 UUID 為準，尚未對應的舊點仍以名稱比對。

## 設定 config.yml

變更後執行 `/portal reload` 或重新啟動。預設值與可填範圍寫在檔案的註解裡。

| key | 說明 |
| --- | --- |
| `language` | 訊息語言 |
| `reserved-names` | 不可當作住家或傳送點名稱的字 |
| `wild.worlds` | 可使用 `/wild` 的世界；清單留空則所有世界都不能用 |
| `wild.cooldown-seconds` | `/wild` 冷卻秒數（1–86400） |
| `wild.radius` | 以目前位置為中心的隨機範圍（格） |
| `wild.attempts` | 找不到安全落點時的重試次數 |
| `wild.show-cooldown` | 冷卻中以血條顯示進度，需安裝 tokaDisplay |
| `wild.bar-color` | 冷卻血條顏色 |
| `tpa.request.seconds` | 請求等待秒數，限 15–30 |
| `tpa.request.window` | 是否另外彈出同意視窗 |
| `tpa.force.delay-seconds` | 強制傳送的倒數秒數，限 3–60 |
| `tpa.silent.invisible-seconds` | 靜默傳送抵達後隱身秒數，限 1–600 |
| `dnd.max-minutes` | 一般玩家每次勿擾最長分鐘數 |
| `help-lines-per-page` | `/portal help` 每頁行數 |
| `window-items-per-page` | 選單清單每頁項目數（玩家可自行調整，範圍 3–30） |
| `window-search-threshold` | 項目超過此數才顯示搜尋／排序按鈕 |
| `window-icons` | 選單按鈕是否顯示圖示（使用遊戲內建圖示） |

## 串接

| 方法／事件 | 參數 | 用途 |
| --- | --- | --- |
| `Portal.portal(player, location[, title])` | 玩家、目的地、標題 | 傳送並記錄到 `/back` 歷史；回傳是否成功 |
| `Portal.toLandClaim(player, claimId)` | 玩家、tokaLand 穩定 ID | 重新驗證本人 UUID 權限，再透過 Portal 事件傳送；供 tokaSigns 等選用整合呼叫 |
| `Portal.toPoint(name, player)` | 傳送點名稱、玩家 | 傳送到公共傳送點 |
| `Portal.Tpa(from, to)` | 發起玩家、目標玩家 | 依發起者層級提出請求、強制或靜默傳送 |
| `PlayerPortalEvent` | `getPlayer()`、`getFromInfo()`、`getToInfo()`、`getFrom()`、`getTo()` | 每次傳送前觸發，可取消 |

## 疑難排解

- **`/wild` 說只能在特定世界使用？** 請在 `wild.worlds` 加入該世界的資料夾名稱。
- **住家指令無法使用？** 住家僅限管理員，且需安裝 tokaRegions。
- **領地清單只顯示部分資料？** tokaLand 只列出已確認為本人 UUID 擁有的領地；未完成身分對照的資料等待玩家登入後由 tokaProfiles 取回。
- **沒有 tokaRegions 能用嗎？** 可以，傳送選單、`/tpa`、傳送點、`/back`、`/wild` 都不受影響。

### Plan 整合

提供玩家住家數、全服住家總數與公開傳送點數，不含座標、世界、住家名稱或建立者。每 `plan.refresh-seconds` 秒更新（預設 30，範圍 5–3600）。尚未對應 UUID 的住家只計入全服總數。Plan 缺少或停用不影響傳送功能。

模式 `plan.mode`：`auto`（預設，偵測到可用的 Plan 即啟用）、`enable`（未就緒時提示）、`disable`（不提供資料）。欄位 `plan.fields`：`all`（預設）、`none` 或指定欄位。

管理指令：`/portal plan status`、`/portal plan mode <auto|enable|disable>`、`/portal plan fields <all|none|欄位...>`，變更即時套用並寫回設定。API（主執行緒）：`planStatusJson()`、`configurePlan(String mode, String[] fields)`，null 表示沿用。

停用欄位或修改欄位文字不會刪除 Plan 已保存的資料；資料保留與閱覽權限由 Plan 管理。

## 依賴

### 必要

| 項目 | 用途 |
| --- | --- |
| Nukkit | 伺服器核心 |

### 選用

| 項目 | 用途 |
| --- | --- |
| tokaDiscordLink | 傳送紀錄送到 Discord |
| tokaDisplay | 頂端倒數條、冷卻血條 |
| tokaEconomy | 舊資料的名稱對應玩家 |
| tokaLand | 領地傳送 |
| tokaProfiles | 城市通、舊資料的名稱對應玩家 |
| tokaRegions | 區域傳送、住家 |
| Plan | 統計展示 |

jar 內已包含，不需另外安裝：tokaStorage（GPL-3.0）、tokaI18n（GPL-3.0）、Gson（Apache-2.0）、SnakeYAML（Apache-2.0）、SQLite JDBC（Apache-2.0）、SLF4J（MIT）。

Java 版本見 `pom.xml`。建置：`build.ps1`。

## 授權與致謝

以 [GNU General Public License v3.0](LICENSE) 授權。Copyright © zisunny104 與貢獻者。

- 感謝 [Ethan940114](https://github.com/Ethan940114) 早期參與住家功能與資料儲存的開發。
- 第三方軟體的授權與來源見 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

[授權沿革與致謝](ACKNOWLEDGMENTS.md)
