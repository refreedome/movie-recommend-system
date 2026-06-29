/**
 * 为还未有真实海报的电影生成文字海报 URL
 * 使用 placehold.co 服务，显示电影标题
 */
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');

const BATCH_SIZE = 500;

// 类型对应颜色
const genreColors = {
  'Action': 'c0392b',
  'Adventure': 'd35400',
  'Animation': '8e44ad',
  'Children': '27ae60',
  'Comedy': 'f39c12',
  'Crime': '2c3e50',
  'Documentary': '16a085',
  'Drama': '2980b9',
  'Fantasy': '6c5ce7',
  'Film-Noir': '1a1a2e',
  'Horror': 'c0392b',
  'Musical': 'e91e63',
  'Mystery': '2c3e50',
  'Romance': 'e74c3c',
  'Sci-Fi': '00b894',
  'Thriller': 'e17055',
  'War': '636e72',
  'Western': 'cd853f',
  'IMAX': '0984e3',
};

function getGenreColor(genres) {
  if (!genres) return '1a1a2e';
  const g = genres.split('|')[0];
  return genreColors[g] || '1a1a2e';
}

async function main() {
  console.log('Step 1: Get movies still using picsum placeholder...');
  
  const movies = await new Promise((resolve, reject) => {
    const proc = spawn('mysql', [
      '-u', 'root', '-p050511', '-h', 'localhost',
      '--default-character-set=utf8mb4', '-N', '-B',
      'movie_recommendation',
      '-e', "SELECT id, title, genres FROM movies WHERE poster LIKE '%picsum.photos%' ORDER BY rating_count DESC, id ASC"
    ], { stdio: ['pipe', 'pipe', 'pipe'] });

    let stdout = '';
    proc.stdout.on('data', d => { stdout += d.toString(); });
    let stderr = '';
    proc.stderr.on('data', d => { stderr += d.toString(); });

    proc.on('close', code => {
      if (code !== 0) return reject(new Error(stderr));
      const lines = stdout.trim().split('\n');
      const result = [];
      for (const line of lines) {
        if (!line.trim()) continue;
        const parts = line.split('\t');
        if (parts.length >= 3) {
          result.push({
            id: parseInt(parts[0], 10),
            title: parts[1],
            genres: parts[2]
          });
        }
      }
      resolve(result);
    });
  });

  console.log(`  Found ${movies.length} movies with placeholder posters`);

  if (movies.length === 0) {
    console.log('All movies already have real posters!');
    return;
  }

  // Step 2: Generate SQL with placehold.co URLs
  console.log('Step 2: Generate update SQL...');
  const sqlFile = path.join(__dirname, 'update_placeholders.sql');
  
  let totalDone = 0;
  for (let i = 0; i < movies.length; i += BATCH_SIZE) {
    const batch = movies.slice(i, i + BATCH_SIZE);
    let sql = "SET NAMES utf8mb4;\n";
    
    for (const m of batch) {
      const color = getGenreColor(m.genres);
      // Extract clean title (remove year in parentheses)
      const cleanTitle = m.title.replace(/\s*\(\d{4}\)\s*$/, '').substring(0, 40);
      const encodedTitle = encodeURIComponent(cleanTitle);
      const posterUrl = `https://placehold.co/300x450/${color}/ffffff?text=${encodedTitle}&font=raleway`;
      sql += `UPDATE movies SET poster = '${posterUrl.replace(/'/g, "\\'")}' WHERE id = ${m.id};\n`;
    }

    fs.writeFileSync(sqlFile, sql, 'utf-8');

    // Execute
    await new Promise((resolve, reject) => {
      const proc = spawn('mysql', [
        '-u', 'root', '-p050511', '-h', 'localhost',
        '--default-character-set=utf8mb4',
        'movie_recommendation'
      ], { stdio: ['pipe', 'pipe', 'pipe'] });

      proc.stdin.write(fs.readFileSync(sqlFile, 'utf-8'));
      proc.stdin.end();

      let err = '';
      proc.stderr.on('data', d => { err += d.toString(); });
      proc.on('close', code => {
        if (code === 0) resolve();
        else reject(new Error(err));
      });
    });

    totalDone += batch.length;
    console.log(`  Updated ${totalDone}/${movies.length}...`);
  }

  // Clean up
  fs.unlinkSync(sqlFile);

  // Step 3: Verify
  console.log('\nVerifying...');
  const checkProc = spawn('mysql', [
    '-u', 'root', '-p050511', '-h', 'localhost',
    '--default-character-set=utf8mb4',
    'movie_recommendation',
    '-e', "SELECT COUNT(*) AS total, SUM(CASE WHEN poster LIKE '%picsum.photos%' THEN 1 ELSE 0 END) AS placeholder, SUM(CASE WHEN poster LIKE '%placehold.co%' THEN 1 ELSE 0 END) AS text_poster, SUM(CASE WHEN poster NOT LIKE '%picsum.photos%' AND poster NOT LIKE '%placehold.co%' THEN 1 ELSE 0 END) AS real_poster FROM movies;"
  ], { stdio: ['pipe', 'pipe', 'pipe'] });

  let checkOut = '';
  checkProc.stdout.on('data', d => { checkOut += d.toString(); });
  checkProc.stderr.on('data', d => { checkOut += d.toString(); });
  await new Promise(resolve => checkProc.on('close', resolve));
  console.log(checkOut);

  console.log('\nDone!');
}

main().catch(err => {
  console.error('Fatal:', err);
  process.exit(1);
});
