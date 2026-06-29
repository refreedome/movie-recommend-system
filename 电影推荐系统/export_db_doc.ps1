$ErrorActionPreference = "Stop"
$db = "movie_recommend"
$user = "root"
$pass = "050511"
$hostname = "localhost"
$outputFile = "d:\电影推荐系统\电影推荐系统\数据库设计文档.docx"

Write-Host "正在导出数据库文档..."

# 获取所有表
$tables = mysql -u $user -p$pass -h $hostname --default-character-set=utf8mb4 -N -e "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA='$db' AND TABLE_TYPE='BASE TABLE' ORDER BY TABLE_NAME;" 2>$null

if (-not $tables) {
    Write-Host "无法获取表列表"
    exit 1
}

$tableList = $tables -split '\s+' | Where-Object { $_ -ne '' -and $_ -notlike '*_bak' }

Write-Host "找到 $($tableList.Count) 张表"

# 创建Word文档
$word = New-Object -ComObject Word.Application
$word.Visible = $false
$doc = $word.Documents.Add()
$selection = $word.Selection

# 设置页面
$doc.PageSetup.TopMargin = 72
$doc.PageSetup.BottomMargin = 72
$doc.PageSetup.LeftMargin = 72
$doc.PageSetup.RightMargin = 72

# 标题
$selection.Style = $doc.Styles.Item("Heading 1")
$selection.Font.Name = "微软雅黑"
$selection.Font.Size = 22
$selection.Font.Bold = $true
$selection.ParagraphFormat.Alignment = 1  # 居中
$selection.TypeText("电影推荐系统 - 数据库设计文档")
$selection.TypeParagraph()
$selection.TypeParagraph()

# 基本信息
$selection.Style = $doc.Styles.Item("Normal")
$selection.Font.Name = "微软雅黑"
$selection.Font.Size = 11
$selection.ParagraphFormat.Alignment = 0  # 左对齐
$selection.TypeText("数据库名称：movie_recommend")
$selection.TypeParagraph()
$selection.TypeText("数据库类型：MySQL 8.0")
$selection.TypeParagraph()
$selection.TypeText("字符集：utf8mb4 / utf8mb4_unicode_ci")
$selection.TypeParagraph()
$selection.TypeText("生成日期：$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')")
$selection.TypeParagraph()
$selection.TypeText("数据表总数：$($tableList.Count) 张")
$selection.TypeParagraph()
$selection.TypeParagraph()

# 表清单
$selection.Style = $doc.Styles.Item("Heading 2")
$selection.Font.Name = "微软雅黑"
$selection.Font.Size = 16
$selection.TypeText("一、数据表清单")
$selection.TypeParagraph()

# 创建表清单
$tableIndex = 0
$selection.Style = $doc.Styles.Item("Normal")
$selection.Font.Name = "微软雅黑"
$selection.Font.Size = 10

foreach ($tbl in $tableList) {
    $tableIndex++
    # 获取行数
    $rowCount = mysql -u $user -p$pass -h $hostname --default-character-set=utf8mb4 -N -e "SELECT COUNT(*) FROM $db.$tbl;" 2>$null
    $rowCount = $rowCount.Trim()
    
    # 获取注释
    $comment = mysql -u $user -p$pass -h $hostname --default-character-set=utf8mb4 -N -e "SELECT TABLE_COMMENT FROM information_schema.TABLES WHERE TABLE_SCHEMA='$db' AND TABLE_NAME='$tbl';" 2>$null
    $comment = $comment.Trim()
    
    $selection.TypeText("$tableIndex. $tbl  (数据行数: $rowCount)")
    $selection.TypeParagraph()
}

$selection.TypeParagraph()

# 详细表结构
$selection.Style = $doc.Styles.Item("Heading 2")
$selection.Font.Name = "微软雅黑"
$selection.Font.Size = 16
$selection.TypeText("二、数据表详细结构")
$selection.TypeParagraph()

# 表说明映射
$tableDesc = @{
    "admin" = "管理员账户表 - 存储系统管理员登录信息"
    "algorithm_config" = "算法参数配置表（管理端）- 存储推荐算法参数配置"
    "algorithm_configs" = "算法参数配置表（用户端）- 存储推荐算法全局配置"
    "evaluation_metrics" = "算法评测指标表 - 存储推荐算法评测结果"
    "favorite" = "用户收藏表（管理端）- 用户收藏的电影"
    "movie" = "电影信息表（管理端）- 电影基础信息"
    "movies" = "电影信息表（用户端）- 完整电影数据，含海报、演员、导演等"
    "movie_comment" = "电影评论表（用户端）- 用户对电影的评论及点赞"
    "movie_list" = "影单表 - 用户创建的电影合集"
    "movie_list_comment" = "影单评论表 - 影单内的讨论留言"
    "movie_list_item" = "影单项目表 - 影单中包含的电影条目"
    "rating" = "评分表（管理端）- 用户对电影的评分记录"
    "ratings" = "评分表（用户端）- 用户评分记录"
    "recommend_log" = "推荐日志表 - 记录推荐历史"
    "tags" = "电影标签表 - 用户为电影打的标签"
    "user" = "用户表（管理端）- 管理端用户信息"
    "users" = "用户表（用户端）- 用户注册账户信息"
    "user_behavior" = "用户行为表 - 记录用户操作行为（评分、评论、收藏等）"
    "user_interest_tag" = "用户兴趣标签表 - 用户兴趣画像标签及权重"
    "user_preference" = "用户偏好设置表 - 推荐算法权重偏好"
}

foreach ($tbl in $tableList) {
    $desc = $tableDesc[$tbl]
    if (-not $desc) { $desc = "" }
    
    # 表标题
    $selection.Style = $doc.Styles.Item("Heading 3")
    $selection.Font.Name = "微软雅黑"
    $selection.Font.Size = 13
    $selection.Font.Bold = $true
    $selection.TypeText("表名：$tbl")
    $selection.TypeParagraph()
    
    $selection.Style = $doc.Styles.Item("Normal")
    $selection.Font.Name = "微软雅黑"
    $selection.Font.Size = 10
    if ($desc) {
        $selection.TypeText("说明：$desc")
        $selection.TypeParagraph()
    }
    
    # 获取字段信息
    $columns = mysql -u $user -p$pass -h $hostname --default-character-set=utf8mb4 -N -e "SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT, EXTRA FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='$db' AND TABLE_NAME='$tbl' ORDER BY ORDINAL_POSITION;" 2>$null
    
    if ($columns) {
        # 创建表格
        $colLines = $columns -split '\n' | Where-Object { $_.Trim() -ne '' }
        $rowCount = $colLines.Count
        
        $tableRange = $selection.Range
        $table = $doc.Tables.Add($tableRange, $rowCount + 1, 6)
        $table.Style = "Table Grid"
        $table.Range.Font.Name = "微软雅黑"
        $table.Range.Font.Size = 9
        
        # 表头
        $headers = @("字段名", "数据类型", "允许为空", "默认值", "说明", "额外属性")
        for ($i = 0; $i -lt 6; $i++) {
            $table.Cell(1, $i + 1).Range.Text = $headers[$i]
            $table.Cell(1, $i + 1).Range.Font.Bold = $true
            $table.Cell(1, $i + 1).Shading.BackgroundPatternColor = 15132390  # 浅灰
        }
        
        # 数据行
        $rowIdx = 1
        foreach ($line in $colLines) {
            $parts = $line -split "`t"
            if ($parts.Count -lt 6) { continue }
            $rowIdx++
            
            $colName = $parts[0].Trim()
            $colType = $parts[1].Trim()
            $nullable = if ($parts[2].Trim() -eq "YES") { "是" } else { "否" }
            $defaultVal = if ($parts[3] -and $parts[3].Trim() -ne "NULL") { $parts[3].Trim() } else { "" }
            $colComment = $parts[4].Trim()
            $extra = $parts[5].Trim()
            
            $values = @($colName, $colType, $nullable, $defaultVal, $colComment, $extra)
            for ($i = 0; $i -lt 6; $i++) {
                $table.Cell($rowIdx, $i + 1).Range.Text = $values[$i]
            }
            
            # 主键高亮
            if ($extra -match "auto_increment") {
                $table.Cell($rowIdx, 1).Range.Font.Bold = $true
            }
        }
        
        $selection.TypeParagraph()
    }
    
    # 获取索引信息
    $indexes = mysql -u $user -p$pass -h $hostname --default-character-set=utf8mb4 -N -e "SELECT INDEX_NAME, GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX), NON_UNIQUE FROM information_schema.STATISTICS WHERE TABLE_SCHEMA='$db' AND TABLE_NAME='$tbl' GROUP BY INDEX_NAME, NON_UNIQUE ORDER BY INDEX_NAME;" 2>$null
    
    if ($indexes -and $indexes.Trim() -ne '') {
        $selection.TypeText("索引信息：")
        $selection.TypeParagraph()
        $idxLines = $indexes -split '\n' | Where-Object { $_.Trim() -ne '' }
        foreach ($idx in $idxLines) {
            $parts = $idx -split "`t"
            if ($parts.Count -ge 3) {
                $idxName = $parts[0].Trim()
                $idxCols = $parts[1].Trim()
                $isUnique = if ($parts[2].Trim() -eq "0") { "唯一索引" } else { "普通索引" }
                if ($idxName -eq "PRIMARY") { $isUnique = "主键" }
                $selection.TypeText("  - $idxName ($isUnique): $idxCols")
                $selection.TypeParagraph()
            }
        }
    }
    
    $selection.TypeParagraph()
}

# 保存文档
$doc.SaveAs([ref]$outputFile, [ref]16)  # 16 = wdFormatDocumentDefault
$doc.Close()
$word.Quit()
[System.Runtime.Interopservices.Marshal]::ReleaseComObject($word) | Out-Null

Write-Host "数据库设计文档已生成: $outputFile"
Write-Host "完成!"
