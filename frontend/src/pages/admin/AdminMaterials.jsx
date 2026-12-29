import React, { useState, useEffect } from 'react';
import { request, downloadFile, viewFile } from '../../api/client';
import Alert from '../../components/Alert';
import Modal from '../../components/Modal';
import { UploadIcon, EyeIcon, DownloadIcon, EditIcon, TrashIcon, SearchIcon } from '../../components/Icons';

const CATEGORIES = [
  { id: 'FACULTY_MATERIAL', label: 'Faculty Material' },
  { id: 'SENIOR_NOTES', label: 'Senior Notes' },
  { id: 'PREVIOUS_YEAR_PAPERS', label: 'Previous Year Papers' },
];

function getCategoryLabel(type) {
  return CATEGORIES.find((c) => c.id === type)?.label || 'Faculty Material';
}

function getFileTag(fileName) {
  const lower = (fileName || '').toLowerCase();
  if (lower.endsWith('.pdf')) return <span className="tag tag-pdf">PDF</span>;
  if (lower.endsWith('.pptx')) return <span className="tag tag-ppt">PPTX</span>;
  if (lower.endsWith('.ppt')) return <span className="tag tag-ppt">PPT</span>;
  return null;
}

export default function AdminMaterials() {
  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [subjects, setSubjects] = useState([]);

  const [selectedBranchId, setSelectedBranchId] = useState('');
  const [selectedSemesterId, setSelectedSemesterId] = useState('');
  const [selectedSubjectId, setSelectedSubjectId] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');

  const [materials, setMaterials] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [uploadError, setUploadError] = useState('');
  const [editError, setEditError] = useState('');
  const [success, setSuccess] = useState('');
  const [downloadingId, setDownloadingId] = useState(null);
  const [viewingId, setViewingId] = useState(null);

  const [isUploadOpen, setIsUploadOpen] = useState(false);
  const [uploadBranchId, setUploadBranchId] = useState('');
  const [uploadSemesterId, setUploadSemesterId] = useState('');
  const [uploadSemesters, setUploadSemesters] = useState([]);
  const [uploadSubjects, setUploadSubjects] = useState([]);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [uploadSubjectId, setUploadSubjectId] = useState('');
  const [uploadCategory, setUploadCategory] = useState('FACULTY_MATERIAL');
  const [file, setFile] = useState(null);
  const [fileInputKey, setFileInputKey] = useState(0);
  const [submitting, setSubmitting] = useState(false);

  const [editingMaterial, setEditingMaterial] = useState(null);
  const [editBranchId, setEditBranchId] = useState('');
  const [editSemesterId, setEditSemesterId] = useState('');
  const [editSemesters, setEditSemesters] = useState([]);
  const [editSubjects, setEditSubjects] = useState([]);
  const [editTitle, setEditTitle] = useState('');
  const [editDesc, setEditDesc] = useState('');
  const [editSubjectId, setEditSubjectId] = useState('');
  const [editCategory, setEditCategory] = useState('FACULTY_MATERIAL');

  useEffect(() => {
    loadBranches();
  }, []);

  useEffect(() => {
    if (selectedBranchId) {
      loadSemesters(selectedBranchId);
    } else {
      setSemesters([]);
      setSelectedSemesterId('');
    }
  }, [selectedBranchId]);

  useEffect(() => {
    if (selectedBranchId && selectedSemesterId) {
      loadSubjects(selectedBranchId, selectedSemesterId);
    } else {
      setSubjects([]);
      setSelectedSubjectId('');
    }
  }, [selectedBranchId, selectedSemesterId]);

  useEffect(() => {
    const timer = setTimeout(() => setDebouncedSearch(searchQuery), 300);
    return () => clearTimeout(timer);
  }, [searchQuery]);

  useEffect(() => {
    loadMaterials();
  }, [selectedBranchId, selectedSemesterId, selectedSubjectId, selectedCategory, debouncedSearch]);

  async function loadBranches() {
    try {
      const res = await request('/api/admin/branches');
      if (res && Array.isArray(res.data)) {
        setBranches(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load branches.');
    }
  }

  async function loadSemesters(branchId) {
    try {
      const res = await request(`/api/admin/semesters?branchId=${branchId}`);
      if (res && Array.isArray(res.data)) {
        setSemesters(res.data);
      }
    } catch (err) {
      setSemesters([]);
    }
  }

  async function loadSubjects(branchId, semesterId) {
    try {
      const res = await request(`/api/admin/subjects?branchId=${branchId}&semesterId=${semesterId}`);
      if (res && Array.isArray(res.data)) {
        setSubjects(res.data);
      }
    } catch (err) {
      setSubjects([]);
    }
  }

  async function loadScopedSemesters(
    branchId,
    setSemList,
    setSemVal,
    setSubList,
    setSubVal,
    onErr,
    preferredSemId = '',
    preferredSubId = ''
  ) {
    if (!branchId) {
      setSemList([]);
      setSemVal('');
      setSubList([]);
      setSubVal('');
      return;
    }
    try {
      const res = await request(`/api/admin/semesters?branchId=${branchId}`);
      const list = res && Array.isArray(res.data) ? res.data : [];
      setSemList(list);
      const nextSemId =
        preferredSemId && list.some((s) => String(s.id) === String(preferredSemId))
          ? String(preferredSemId)
          : list[0]?.id
          ? String(list[0].id)
          : '';
      setSemVal(nextSemId);
      await loadScopedSubjects(branchId, nextSemId, setSubList, setSubVal, onErr, preferredSubId);
    } catch (err) {
      setSemList([]);
      setSemVal('');
      setSubList([]);
      setSubVal('');
      onErr(err.message || 'Failed to load semesters.');
    }
  }

  async function loadScopedSubjects(
    branchId,
    semesterId,
    setSubList,
    setSubVal,
    onErr,
    preferredSubId = ''
  ) {
    if (!branchId || !semesterId) {
      setSubList([]);
      setSubVal('');
      return;
    }
    try {
      const res = await request(`/api/admin/subjects?branchId=${branchId}&semesterId=${semesterId}`);
      const list = res && Array.isArray(res.data) ? res.data : [];
      setSubList(list);
      const nextSubId =
        preferredSubId && list.some((s) => String(s.id) === String(preferredSubId))
          ? String(preferredSubId)
          : list[0]?.id
          ? String(list[0].id)
          : '';
      setSubVal(nextSubId);
    } catch (err) {
      setSubList([]);
      setSubVal('');
      onErr(err.message || 'Failed to load subjects.');
    }
  }

  async function openUploadModal() {
    setUploadError('');
    setTitle('');
    setDescription('');
    setUploadCategory('FACULTY_MATERIAL');
    setFile(null);
    setFileInputKey((k) => k + 1);
    const initBranch = selectedBranchId || (branches[0]?.id ? String(branches[0].id) : '');
    setUploadBranchId(String(initBranch));
    setIsUploadOpen(true);
    await loadScopedSemesters(
      initBranch,
      setUploadSemesters,
      setUploadSemesterId,
      setUploadSubjects,
      setUploadSubjectId,
      setUploadError,
      selectedSemesterId,
      selectedSubjectId
    );
  }

  async function loadMaterials() {
    try {
      setLoading(true);
      let url = '/api/admin/materials?';
      if (selectedBranchId) url += `branchId=${selectedBranchId}&`;
      if (selectedSemesterId) url += `semesterId=${selectedSemesterId}&`;
      if (selectedSubjectId) url += `subjectId=${selectedSubjectId}&`;
      if (selectedCategory) url += `materialType=${selectedCategory}&`;
      if (debouncedSearch) url += `search=${encodeURIComponent(debouncedSearch)}&`;

      const res = await request(url);
      if (res && Array.isArray(res.data)) {
        setMaterials(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load study materials.');
    } finally {
      setLoading(false);
    }
  }

  async function handleUploadSubmit(e) {
    e.preventDefault();
    setUploadError('');
    setSuccess('');

    if (!file) {
      setUploadError('Choose a PDF, PPT, or PPTX file.');
      return;
    }

    const lowerName = file.name.toLowerCase();
    if (!lowerName.endsWith('.pdf') && !lowerName.endsWith('.ppt') && !lowerName.endsWith('.pptx')) {
      setUploadError('Only PDF (.pdf) and PowerPoint (.ppt, .pptx) files are accepted.');
      return;
    }

    setSubmitting(true);
    try {
      const formData = new FormData();
      formData.append('title', title);
      if (description) formData.append('description', description);
      formData.append('subjectId', uploadSubjectId);
      formData.append('materialType', uploadCategory);
      formData.append('file', file);

      await request('/api/admin/materials', {
        method: 'POST',
        body: formData,
      });

      setSuccess(`Uploaded "${title}".`);
      setIsUploadOpen(false);
      setTitle('');
      setDescription('');
      setUploadCategory('FACULTY_MATERIAL');
      setFile(null);
      setFileInputKey((k) => k + 1);
      await loadMaterials();
    } catch (err) {
      setUploadError(err.message || 'Upload failed.');
    } finally {
      setSubmitting(false);
    }
  }

  async function openEditModal(mat) {
    setEditError('');
    setEditingMaterial(mat);
    setEditTitle(mat.title);
    setEditDesc(mat.description || '');
    setEditBranchId(String(mat.branchId || ''));
    setEditCategory(mat.materialType || 'FACULTY_MATERIAL');
    await loadScopedSemesters(
      mat.branchId,
      setEditSemesters,
      setEditSemesterId,
      setEditSubjects,
      setEditSubjectId,
      setEditError,
      mat.semesterId,
      mat.subjectId
    );
  }

  async function handleEditSubmit(e) {
    e.preventDefault();
    setEditError('');
    setSuccess('');
    setSubmitting(true);

    try {
      await request(`/api/admin/materials/${editingMaterial.id}`, {
        method: 'PUT',
        body: JSON.stringify({
          title: editTitle,
          description: editDesc,
          subjectId: Number(editSubjectId),
          materialType: editCategory,
        }),
      });

      setSuccess(`Updated "${editTitle}".`);
      setEditingMaterial(null);
      await loadMaterials();
    } catch (err) {
      setEditError(err.message || 'Update failed.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, matTitle) {
    if (!window.confirm(`Delete "${matTitle}"? The stored file will also be removed.`)) {
      return;
    }

    try {
      setError('');
      await request(`/api/admin/materials/${id}`, { method: 'DELETE' });
      setSuccess(`Deleted "${matTitle}".`);
      await loadMaterials();
    } catch (err) {
      setError(err.message || 'Failed to delete material.');
    }
  }

  async function handleDownload(mat) {
    try {
      setDownloadingId(mat.id);
      await downloadFile(`/api/admin/materials/${mat.id}/download`, mat.fileName);
    } catch (err) {
      setError(`Download failed: ${err.message}`);
    } finally {
      setDownloadingId(null);
    }
  }

  async function handleView(mat) {
    try {
      setViewingId(mat.id);
      await viewFile(`/api/admin/materials/${mat.id}/view`);
    } catch (err) {
      setError(`Unable to open document: ${err.message}`);
    } finally {
      setViewingId(null);
    }
  }

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Materials</h1>
          <p className="page-subtitle">Upload and manage PDF, PPT, and PPTX study files (max 20 MB).</p>
        </div>
        <button type="button" onClick={openUploadModal} className="btn btn-primary btn-sm">
          <UploadIcon size={15} />
          <span>Upload material</span>
        </button>
      </header>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="filter-bar filter-bar-5">
        <div className="form-group">
          <label htmlFor="amat-branch" className="form-label">
            Branch
          </label>
          <select
            id="amat-branch"
            className="form-control"
            value={selectedBranchId}
            onChange={(e) => {
              setSelectedBranchId(e.target.value);
              setSelectedSemesterId('');
              setSelectedSubjectId('');
            }}
          >
            <option value="">All branches</option>
            {branches.map((b) => (
              <option key={b.id} value={b.id}>
                {b.name}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="amat-sem" className="form-label">
            Semester
          </label>
          <select
            id="amat-sem"
            className="form-control"
            value={selectedSemesterId}
            onChange={(e) => {
              setSelectedSemesterId(e.target.value);
              setSelectedSubjectId('');
            }}
            disabled={!selectedBranchId}
          >
            <option value="">All semesters</option>
            {semesters.map((s) => (
              <option key={s.id} value={s.id}>
                Semester {s.semesterNumber}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="amat-sub" className="form-label">
            Subject
          </label>
          <select
            id="amat-sub"
            className="form-control"
            value={selectedSubjectId}
            onChange={(e) => setSelectedSubjectId(e.target.value)}
            disabled={!selectedSemesterId}
          >
            <option value="">All subjects</option>
            {subjects.map((sub) => (
              <option key={sub.id} value={sub.id}>
                {sub.code} — {sub.name}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="amat-cat" className="form-label">
            Category
          </label>
          <select
            id="amat-cat"
            className="form-control"
            value={selectedCategory}
            onChange={(e) => setSelectedCategory(e.target.value)}
          >
            <option value="">All categories</option>
            {CATEGORIES.map((cat) => (
              <option key={cat.id} value={cat.id}>
                {cat.label}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="amat-search" className="form-label">
            Search
          </label>
          <div className="search-field">
            <span className="search-field-icon">
              <SearchIcon size={15} />
            </span>
            <input
              id="amat-search"
              type="search"
              className="form-control"
              placeholder="Title or topic"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
          </div>
        </div>
      </div>

      {loading ? (
        <div className="state-box" role="status">
          Loading materials...
        </div>
      ) : materials.length === 0 ? (
        <div className="state-box">
          <div className="state-title">No materials found</div>
          <p>Use Upload material to add a PDF or PowerPoint file.</p>
        </div>
      ) : (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th scope="col">ID</th>
                <th scope="col">Title and file</th>
                <th scope="col">Category</th>
                <th scope="col">Subject</th>
                <th scope="col">Size</th>
                <th scope="col">Uploaded by</th>
                <th scope="col" className="cell-actions">Actions</th>
              </tr>
            </thead>
            <tbody>
              {materials.map((mat) => (
                <tr key={mat.id}>
                  <td className="tabular cell-nowrap">#{mat.id}</td>
                  <td>
                    <div className="row-title table-title-row">
                      {getFileTag(mat.fileName)}
                      <span className="cell-primary">{mat.title}</span>
                    </div>
                    {mat.description && <div className="cell-secondary">{mat.description}</div>}
                    <div className="cell-secondary">{mat.fileName}</div>
                  </td>
                  <td className="cell-nowrap">{getCategoryLabel(mat.materialType)}</td>
                  <td>
                    <div className="cell-primary">{mat.subjectCode} — {mat.subjectName}</div>
                    <div className="cell-secondary">
                      {mat.branchName}, Sem {mat.semesterNumber}
                    </div>
                  </td>
                  <td className="tabular cell-nowrap">
                    {(mat.fileSize / (1024 * 1024)).toFixed(2)} MB
                  </td>
                  <td className="cell-nowrap">{mat.uploaderName}</td>
                  <td className="cell-actions">
                    <div className="action-group">
                      <button
                        type="button"
                        onClick={() => handleView(mat)}
                        disabled={viewingId === mat.id}
                        className="btn btn-secondary btn-sm"
                        aria-label={`View ${mat.title}`}
                      >
                        <EyeIcon size={14} />
                        <span>View</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDownload(mat)}
                        disabled={downloadingId === mat.id}
                        className="btn btn-secondary btn-sm"
                        aria-label={`Download ${mat.title}`}
                      >
                        <DownloadIcon size={14} />
                        <span>Download</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => openEditModal(mat)}
                        className="btn btn-secondary btn-sm"
                        aria-label={`Edit ${mat.title}`}
                      >
                        <EditIcon size={14} />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDelete(mat.id, mat.title)}
                        className="btn btn-danger btn-sm"
                        aria-label={`Delete ${mat.title}`}
                      >
                        <TrashIcon size={14} />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal
        isOpen={isUploadOpen}
        title="Upload study material"
        onClose={() => setIsUploadOpen(false)}
      >
        <Alert type="danger" message={uploadError} onClose={() => setUploadError('')} />

        <form onSubmit={handleUploadSubmit}>
          <div className="form-group">
            <label htmlFor="up-category" className="form-label">
              Category
            </label>
            <select
              id="up-category"
              className="form-control"
              required
              value={uploadCategory}
              onChange={(e) => setUploadCategory(e.target.value)}
            >
              {CATEGORIES.map((cat) => (
                <option key={cat.id} value={cat.id}>
                  {cat.label}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label htmlFor="up-title" className="form-label">
              Title
            </label>
            <input
              id="up-title"
              type="text"
              required
              className="form-control"
              placeholder="e.g. Unit 2 AVL Trees notes"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="up-desc" className="form-label">
              Description (optional)
            </label>
            <textarea
              id="up-desc"
              className="form-control"
              placeholder="Short note on what this file covers"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="up-branch" className="form-label">
                Branch
              </label>
              <select
                id="up-branch"
                className="form-control"
                required
                value={uploadBranchId}
                onChange={(e) => {
                  const next = e.target.value;
                  setUploadBranchId(next);
                  loadScopedSemesters(
                    next,
                    setUploadSemesters,
                    setUploadSemesterId,
                    setUploadSubjects,
                    setUploadSubjectId,
                    setUploadError
                  );
                }}
              >
                <option value="">Select branch</option>
                {branches.map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="up-sem" className="form-label">
                Semester
              </label>
              <select
                id="up-sem"
                className="form-control"
                required
                value={uploadSemesterId}
                onChange={(e) => {
                  const next = e.target.value;
                  setUploadSemesterId(next);
                  loadScopedSubjects(
                    uploadBranchId,
                    next,
                    setUploadSubjects,
                    setUploadSubjectId,
                    setUploadError
                  );
                }}
                disabled={uploadSemesters.length === 0}
              >
                <option value="">
                  {uploadSemesters.length === 0 ? 'No semesters' : 'Select semester'}
                </option>
                {uploadSemesters.map((s) => (
                  <option key={s.id} value={s.id}>
                    Semester {s.semesterNumber}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-group">
            <label htmlFor="up-sub" className="form-label">
              Subject
            </label>
            <select
              id="up-sub"
              className="form-control"
              required
              value={uploadSubjectId}
              onChange={(e) => setUploadSubjectId(e.target.value)}
              disabled={uploadSubjects.length === 0}
            >
              <option value="">
                {uploadSubjects.length === 0 ? 'No subjects available' : 'Select subject'}
              </option>
              {uploadSubjects.map((sub) => (
                <option key={sub.id} value={sub.id}>
                  {sub.code} — {sub.name}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label htmlFor="up-file" className="form-label">
              Document file (PDF, PPT, or PPTX, max 20 MB)
            </label>
            <input
              id="up-file"
              key={fileInputKey}
              type="file"
              accept=".pdf,.ppt,.pptx,application/pdf,application/vnd.ms-powerpoint,application/vnd.openxmlformats-officedocument.presentationml.presentation"
              required
              className="form-control"
              onChange={(e) => setFile(e.target.files[0] || null)}
            />
          </div>

          <div className="modal-actions">
            <button type="button" onClick={() => setIsUploadOpen(false)} className="btn btn-secondary">
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting || !uploadSubjectId}
              className="btn btn-primary"
            >
              {submitting ? 'Uploading...' : 'Upload file'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal
        isOpen={Boolean(editingMaterial)}
        title="Edit material details"
        onClose={() => setEditingMaterial(null)}
      >
        <Alert type="danger" message={editError} onClose={() => setEditError('')} />

        <form onSubmit={handleEditSubmit}>
          <div className="form-group">
            <label htmlFor="ed-category" className="form-label">
              Category
            </label>
            <select
              id="ed-category"
              className="form-control"
              required
              value={editCategory}
              onChange={(e) => setEditCategory(e.target.value)}
            >
              {CATEGORIES.map((cat) => (
                <option key={cat.id} value={cat.id}>
                  {cat.label}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label htmlFor="ed-title" className="form-label">
              Title
            </label>
            <input
              id="ed-title"
              type="text"
              required
              className="form-control"
              value={editTitle}
              onChange={(e) => setEditTitle(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="ed-desc" className="form-label">
              Description
            </label>
            <textarea
              id="ed-desc"
              className="form-control"
              value={editDesc}
              onChange={(e) => setEditDesc(e.target.value)}
            />
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="ed-branch" className="form-label">
                Branch
              </label>
              <select
                id="ed-branch"
                className="form-control"
                required
                value={editBranchId}
                onChange={(e) => {
                  const next = e.target.value;
                  setEditBranchId(next);
                  loadScopedSemesters(
                    next,
                    setEditSemesters,
                    setEditSemesterId,
                    setEditSubjects,
                    setEditSubjectId,
                    setEditError
                  );
                }}
              >
                <option value="">Select branch</option>
                {branches.map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="ed-sem" className="form-label">
                Semester
              </label>
              <select
                id="ed-sem"
                className="form-control"
                required
                value={editSemesterId}
                onChange={(e) => {
                  const next = e.target.value;
                  setEditSemesterId(next);
                  loadScopedSubjects(
                    editBranchId,
                    next,
                    setEditSubjects,
                    setEditSubjectId,
                    setEditError
                  );
                }}
                disabled={editSemesters.length === 0}
              >
                <option value="">
                  {editSemesters.length === 0 ? 'No semesters' : 'Select semester'}
                </option>
                {editSemesters.map((s) => (
                  <option key={s.id} value={s.id}>
                    Semester {s.semesterNumber}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-group">
            <label htmlFor="ed-sub" className="form-label">
              Subject
            </label>
            <select
              id="ed-sub"
              className="form-control"
              required
              value={editSubjectId}
              onChange={(e) => setEditSubjectId(e.target.value)}
              disabled={editSubjects.length === 0}
            >
              <option value="">
                {editSubjects.length === 0 ? 'No subjects available' : 'Select subject'}
              </option>
              {editSubjects.map((sub) => (
                <option key={sub.id} value={sub.id}>
                  {sub.code} — {sub.name}
                </option>
              ))}
            </select>
          </div>

          <div className="modal-actions">
            <button type="button" onClick={() => setEditingMaterial(null)} className="btn btn-secondary">
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting || !editSubjectId}
              className="btn btn-primary"
            >
              {submitting ? 'Saving...' : 'Save changes'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
