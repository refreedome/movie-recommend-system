const { execSync } = require('child_process');
const { Document, Packer, Paragraph, TextRun, Table, TableRow, TableCell, 
        HeadingLevel, AlignmentType, BorderStyle, WidthType, ShadingType } = require('docx');
const fs = require('fs');

const DB = 'movie_recommend';
const USER = 'root';
const PASS = '050511';

function mysql(query) {
  try {
    const result = execSync(
      `mysql -u ${USER} -p${PASS} -h localhost --default-character-set=utf8mb4 -N -e "${query.replace(/"/g, '\\"')}" ${DB} 2>nul`,
      { encoding: 'utf8', maxBuffer: 10 * 1024 * 1024 }
    );
    return result.trim();
  } catch(e) { return ''; }
}

function mysqlInfo(query) {
  try {
    const result = execSync(
      `mysql -u ${USER} -p${PASS} -h localhost --default-character-set=utf8mb4 -N -e "${query.replace(/"/g, '\\"')}" information_schema 2>nul`,
      { encoding: 'utf8', maxBuffer: 10 * 1024 * 1024 }
    );
    return result.trim();
  } catch(e) { return ''; }
}

// Get all tables
const tablesRaw = mysqlInfo(`SELECT TABLE_NAME FROM TABLES WHERE TABLE_SCHEMA='${DB}' AND TABLE_TYPE='BASE TABLE' ORDER BY TABLE_NAME`);
const allTables = tablesRaw.split('\n').map(t => t.trim()).filter(t => t && !t.endsWith('_bak'));

console.log(`Found ${allTables.length} tables:`, allTables.join(', '));

// Table descriptions
const tableDesc = {
  "admin": "管理员账户表 - 存储系统管理员登录信息，含用户名、密码、头像",
  "algorithm_config": "算法参数配置表（管理端）- 存储推荐算法各参数配置，支持按用户组区分",
  "algorithm_configs": "算法参数配置表（用户端）- 存储推荐算法的全局默认配置参数",
  "evaluation_metrics": "算法评测指标表 - 记录推荐算法的评测结果，包含精确率、召回率、覆盖率等",
  "favorite": "用户收藏表（管理端）- 记录用户收藏的电影",
  "movie": "电影信息表（管理端）- 存储电影基础信息，含标题、类型、平均评分",
  "movies": "电影信息表（用户端）- 完整的电影数据，含海报URL、演员、导演、编剧、时长、描述等",
  "movie_comment": "电影评论表（用户端）- 用户对电影的评论及点赞数",
  "movie_list": "影单表 - 用户创建的电影合集，支持协作",
  "movie_list_comment": "影单评论表 - 影单内的讨论留言",
  "movie_list_item": "影单项目表 - 影单中包含的电影条目及排序",
  "rating": "评分表（管理端）- 用户对电影的评分记录，带时间戳",
  "ratings": "评分表（用户端）- 用户评分记录，含评分值和时间戳",
  "recommend_log": "推荐日志表 - 记录推荐算法的推荐历史",
  "tags": "电影标签表 - 用户为电影打的标签，含用户ID、电影ID、标签内容",
  "user": "用户表（管理端）- 管理端用户信息，含偏好类型、性别、年龄、活跃状态",
  "users": "用户表（用户端）- 用户注册账户信息，含昵称、头像、个人简介",
  "user_behavior": "用户行为表 - 记录用户操作行为（评分、评论、收藏等），含行为类型和评分值",
  "user_interest_tag": "用户兴趣标签表 - 用户兴趣画像的标签及权重，用于个性化推荐",
  "user_preference": "用户偏好设置表 - 推荐算法中协同过滤和内容推荐的权重偏好"
};

// Build paragraphs
const paragraphs = [];

// Title
paragraphs.push(new Paragraph({
  text: '电影推荐系统 - 数据库设计文档',
  heading: HeadingLevel.TITLE,
  alignment: AlignmentType.CENTER,
  spacing: { after: 400 }
}));

// Basic info
const info = [
  `数据库名称：${DB}`,
  '数据库类型：MySQL 8.0',
  '字符集：utf8mb4 / utf8mb4_unicode_ci',
  `生成日期：${new Date().toISOString().slice(0, 19).replace('T', ' ')}`,
  `数据表总数：${allTables.length} 张`
];
info.forEach(t => paragraphs.push(new Paragraph({ text: t, spacing: { after: 100 } })));
paragraphs.push(new Paragraph({ text: '', spacing: { after: 200 } }));

// Table list
paragraphs.push(new Paragraph({ text: '一、数据表清单', heading: HeadingLevel.HEADING_1, spacing: { before: 400, after: 200 } }));

for (let i = 0; i < allTables.length; i++) {
  const tbl = allTables[i];
  const count = mysql(`SELECT COUNT(*) FROM ${tbl}`);
  paragraphs.push(new Paragraph({
    text: `${i + 1}. ${tbl}  (数据行数: ${count})`,
    spacing: { after: 80 }
  }));
}

paragraphs.push(new Paragraph({ text: '', spacing: { after: 200 } }));

// Detailed table structures
paragraphs.push(new Paragraph({ text: '二、数据表详细结构', heading: HeadingLevel.HEADING_1, spacing: { before: 400, after: 200 } }));

for (const tbl of allTables) {
  const desc = tableDesc[tbl] || '';
  
  paragraphs.push(new Paragraph({
    text: `表名：${tbl}`,
    heading: HeadingLevel.HEADING_2,
    spacing: { before: 300, after: 100 }
  }));
  
  if (desc) {
    paragraphs.push(new Paragraph({
      text: `说明：${desc}`,
      spacing: { after: 100 }
    }));
  }

  // Get columns
  const colsRaw = mysqlInfo(`SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT, EXTRA FROM COLUMNS WHERE TABLE_SCHEMA='${DB}' AND TABLE_NAME='${tbl}' ORDER BY ORDINAL_POSITION`);
  const colLines = colsRaw.split('\n').map(l => l.trim()).filter(l => l);

  if (colLines.length > 0) {
    // Create table
    const headerRow = new TableRow({
      tableHeader: true,
      children: ['字段名', '数据类型', '允许为空', '默认值', '说明', '额外属性'].map((h, i) =>
        new TableCell({
          children: [new Paragraph({ text: h, bold: true, alignment: AlignmentType.CENTER })],
          width: { size: i === 0 ? 1800 : i === 1 ? 1600 : i === 4 ? 2400 : 1000, type: WidthType.DXA },
          shading: { fill: 'D9E2F3', type: ShadingType.CLEAR }
        })
      )
    });

    const rows = [headerRow];
    for (const line of colLines) {
      const parts = line.split('\t');
      if (parts.length < 6) continue;
      const name = parts[0].trim();
      const type = parts[1].trim();
      const nullable = parts[2].trim() === 'YES' ? '是' : '否';
      const def = (parts[3] && parts[3].trim() !== 'NULL') ? parts[3].trim() : '';
      const comment = parts[4].trim();
      const extra = parts[5].trim();
      
      const isPK = extra.includes('auto_increment');
      rows.push(new TableRow({
        children: [name, type, nullable, def, comment, extra].map((v, i) =>
          new TableCell({
            children: [new Paragraph({ text: v, bold: isPK && i === 0, fontSize: 18 })],
            width: { size: i === 0 ? 1800 : i === 1 ? 1600 : i === 4 ? 2400 : 1000, type: WidthType.DXA }
          })
        )
      }));
    }

    paragraphs.push(new Table({
      rows,
      width: { size: 100, type: WidthType.PERCENTAGE }
    }));
    paragraphs.push(new Paragraph({ text: '', spacing: { after: 100 } }));

    // Indexes
    const idxRaw = mysqlInfo(`SELECT INDEX_NAME, GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX), NON_UNIQUE FROM STATISTICS WHERE TABLE_SCHEMA='${DB}' AND TABLE_NAME='${tbl}' GROUP BY INDEX_NAME, NON_UNIQUE ORDER BY INDEX_NAME`);
    const idxLines = idxRaw.split('\n').map(l => l.trim()).filter(l => l);
    if (idxLines.length > 0) {
      paragraphs.push(new Paragraph({ text: '索引信息：', bold: true, spacing: { after: 80 } }));
      for (const idx of idxLines) {
        const parts = idx.split('\t');
        if (parts.length >= 3) {
          const idxName = parts[0].trim();
          const idxCols = parts[1].trim();
          const isUnique = parts[2].trim() === '0' ? '唯一索引' : '普通索引';
          const label = idxName === 'PRIMARY' ? '主键' : isUnique;
          paragraphs.push(new Paragraph({
            text: `  - ${idxName} (${label}): ${idxCols}`,
            fontSize: 18,
            spacing: { after: 40 }
          }));
        }
      }
    }
  }
  
  paragraphs.push(new Paragraph({ text: '', spacing: { after: 300 } }));
}

// Create and save document
const doc = new Document({
  sections: [{
    properties: {},
    children: paragraphs
  }]
});

const outPath = 'd:\\电影推荐系统\\电影推荐系统\\数据库设计文档.docx';
Packer.toBuffer(doc).then(buffer => {
  fs.writeFileSync(outPath, buffer);
  console.log(`文档已生成: ${outPath}`);
}).catch(err => console.error(err));
